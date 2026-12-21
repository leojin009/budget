package com.budget.service;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.budget.dto.BudgetExecutionImportRow;
import com.budget.dto.ImportResultVO;
import com.budget.dto.ImportTemplateConstants;
import com.budget.entity.BudgetExecution;
import com.budget.entity.Project;
import com.budget.mapper.BudgetExecutionMapper;
import com.budget.mapper.DepartmentMapper;
import com.budget.mapper.ProjectMapper;
import com.budget.mapper.SubjectMapper;
import com.budget.mapper.SysUserMapper;
import com.budget.util.HierarchyQueryHelper;
import com.budget.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class BudgetExecutionService {

    private final BudgetExecutionMapper executionMapper;
    private final DepartmentMapper departmentMapper;
    private final SubjectMapper subjectMapper;
    private final ProjectMapper projectMapper;
    private final SysUserMapper userMapper;

    public Page<BudgetExecution> page(int pageNum, int pageSize, Integer year, Integer month,
                                      Long departmentId, Long subjectId) {
        Long deptFilter = SecurityUtil.getDepartmentFilterForDataScope(userMapper);
        List<Long> deptIds = HierarchyQueryHelper.resolveDepartmentFilterIds(departmentMapper, deptFilter, departmentId);
        List<Long> subIds = subjectId != null ? HierarchyQueryHelper.subjectSubtreeIds(subjectMapper, subjectId) : null;
        LambdaQueryWrapper<BudgetExecution> q = new LambdaQueryWrapper<>();
        q.eq(year != null, BudgetExecution::getExecYear, year)
         .eq(month != null, BudgetExecution::getExecMonth, month)
         .orderByDesc(BudgetExecution::getExecYear, BudgetExecution::getExecMonth);
        boolean noMatch = (deptIds != null && deptIds.isEmpty()) || (subIds != null && subIds.isEmpty());
        if (noMatch) {
            q.apply("1=0");
        } else {
            if (deptIds != null) {
                q.in(BudgetExecution::getDepartmentId, deptIds);
            }
            if (subIds != null) {
                q.in(BudgetExecution::getSubjectId, subIds);
            }
        }
        Page<BudgetExecution> page = executionMapper.selectPage(new Page<>(pageNum, pageSize), q);
        fillNames(page.getRecords());
        return page;
    }

    public BudgetExecution getById(Long id) {
        BudgetExecution e = executionMapper.selectById(id);
        if (e != null) fillNames(List.of(e));
        return e;
    }

    public void save(BudgetExecution execution) {
        validateExecution(execution);
        Long uid = SecurityUtil.getCurrentUserId();
        Long deptFilter = SecurityUtil.getDepartmentFilterForDataScope(userMapper);
        if (deptFilter != null && !deptFilter.equals(execution.getDepartmentId())) {
            throw new RuntimeException("部门填报人只能填报本部门执行数据");
        }
        execution.setCreatedBy(uid);
        executionMapper.insert(execution);
    }

    public void update(BudgetExecution execution) {
        validateExecution(execution);
        Long deptFilter = SecurityUtil.getDepartmentFilterForDataScope(userMapper);
        if (deptFilter != null) {
            BudgetExecution existing = executionMapper.selectById(execution.getId());
            if (existing == null || !existing.getDepartmentId().equals(deptFilter)) {
                throw new RuntimeException("无权限修改");
            }
        }
        executionMapper.updateById(execution);
    }

    public void deleteById(Long id) {
        Long deptFilter = SecurityUtil.getDepartmentFilterForDataScope(userMapper);
        if (deptFilter != null) {
            BudgetExecution existing = executionMapper.selectById(id);
            if (existing == null || !existing.getDepartmentId().equals(deptFilter)) {
                throw new RuntimeException("无权限删除");
            }
        }
        executionMapper.deleteById(id);
    }

    public void writeImportTemplate(OutputStream out) {
        BudgetExecutionImportRow sample = new BudgetExecutionImportRow();
        sample.setExecYear(2025);
        sample.setExecMonth(3);
        sample.setDepartmentPath("销售部 / 销售一部");
        sample.setSubjectPath("费用类 / 办公费用");
        sample.setProjectName("项目A");
        sample.setActualAmount(new BigDecimal("5800.50"));
        sample.setRemark(ImportTemplateConstants.SAMPLE_ROW_REMARK);
        EasyExcel.write(out, BudgetExecutionImportRow.class).sheet("预算执行").doWrite(List.of(sample));
    }

    public ImportResultVO importFromExcel(InputStream in) throws IOException {
        List<BudgetExecutionImportRow> rows = EasyExcel.read(in).head(BudgetExecutionImportRow.class).sheet().doReadSync();
        if (rows.size() > 5000) {
            throw new RuntimeException("单次最多导入 5000 行");
        }
        Map<String, Long> deptMap = HierarchyQueryHelper.departmentPathToIdMap(departmentMapper);
        Map<String, Long> subMap = HierarchyQueryHelper.subjectPathToIdMap(subjectMapper);
        Map<String, Long> projByName = buildUniqueProjectNameMap();
        ImportResultVO vo = new ImportResultVO(0, 0, new ArrayList<>());
        int excelRow = 2;
        for (BudgetExecutionImportRow r : rows) {
            if (ImportTemplateConstants.isSkippedSampleRemark(r.getRemark())) {
                excelRow++;
                continue;
            }
            if (isExecImportRowEmpty(r)) {
                excelRow++;
                continue;
            }
            try {
                save(toExecutionFromImport(r, deptMap, subMap, projByName));
                vo.setSuccess(vo.getSuccess() + 1);
            } catch (RuntimeException e) {
                vo.setFail(vo.getFail() + 1);
                vo.getErrors().add("第" + excelRow + "行：" + e.getMessage());
            }
            excelRow++;
        }
        return vo;
    }

    private static boolean isExecImportRowEmpty(BudgetExecutionImportRow r) {
        if (r == null) {
            return true;
        }
        return r.getExecYear() == null
            && r.getExecMonth() == null
            && blank(r.getDepartmentPath())
            && blank(r.getSubjectPath())
            && blank(r.getProjectName())
            && r.getActualAmount() == null
            && blank(r.getRemark());
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private Map<String, Long> buildUniqueProjectNameMap() {
        Map<String, Long> m = new HashMap<>();
        for (Project p : projectMapper.selectList(new LambdaQueryWrapper<>())) {
            if (p.getName() == null || p.getName().isBlank()) {
                continue;
            }
            String k = p.getName().trim();
            if (m.containsKey(k)) {
                throw new RuntimeException("存在重名项目「" + k + "」，请先在项目维护中区分名称后再导入");
            }
            m.put(k, p.getId());
        }
        return m;
    }

    private BudgetExecution toExecutionFromImport(
        BudgetExecutionImportRow r,
        Map<String, Long> deptMap,
        Map<String, Long> subMap,
        Map<String, Long> projByName
    ) {
        if (r.getExecYear() == null) {
            throw new RuntimeException("执行年度不能为空");
        }
        if (r.getExecMonth() == null || r.getExecMonth() < 1 || r.getExecMonth() > 12) {
            throw new RuntimeException("执行月份须为 1-12");
        }
        String dp = blank(r.getDepartmentPath()) ? "" : r.getDepartmentPath().trim();
        String sp = blank(r.getSubjectPath()) ? "" : r.getSubjectPath().trim();
        if (dp.isEmpty()) {
            throw new RuntimeException("部门路径不能为空");
        }
        if (sp.isEmpty()) {
            throw new RuntimeException("科目路径不能为空");
        }
        Long deptId = deptMap.get(dp);
        if (deptId == null) {
            throw new RuntimeException("未找到部门「" + dp + "」（须与系统部门全路径一致，层级间用「 / 」分隔）");
        }
        Long subId = subMap.get(sp);
        if (subId == null) {
            throw new RuntimeException("未找到科目「" + sp + "」");
        }
        if (!HierarchyQueryHelper.isSubjectLeaf(subjectMapper, subId)) {
            throw new RuntimeException("科目须为末级：「" + sp + "」");
        }
        if (r.getActualAmount() == null || r.getActualAmount().signum() < 0) {
            throw new RuntimeException("实际金额须为非负数");
        }
        Long projId = null;
        if (!blank(r.getProjectName())) {
            String pn = r.getProjectName().trim();
            projId = projByName.get(pn);
            if (projId == null) {
                throw new RuntimeException("未找到项目「" + pn + "」");
            }
        }
        BudgetExecution e = new BudgetExecution();
        e.setExecYear(r.getExecYear());
        e.setExecMonth(r.getExecMonth());
        e.setDepartmentId(deptId);
        e.setSubjectId(subId);
        e.setProjectId(projId);
        e.setActualAmount(r.getActualAmount());
        e.setRemark(blank(r.getRemark()) ? null : r.getRemark().trim());
        return e;
    }

    private void validateExecution(BudgetExecution execution) {
        if (execution.getExecYear() == null) throw new RuntimeException("年度不能为空");
        if (execution.getExecMonth() == null) throw new RuntimeException("月份不能为空");
        if (execution.getDepartmentId() == null) throw new RuntimeException("部门不能为空");
        if (execution.getSubjectId() == null) throw new RuntimeException("科目不能为空");
        if (execution.getActualAmount() == null || execution.getActualAmount().signum() < 0) throw new RuntimeException("实际金额不能为空或负数");
    }

    private void fillNames(List<BudgetExecution> list) {
        if (list == null || list.isEmpty()) return;
        Map<Long, String> deptMap = new HashMap<>();
        Map<Long, String> subMap = new HashMap<>();
        Map<Long, String> projMap = new HashMap<>();
        for (BudgetExecution e : list) {
            if (e.getDepartmentId() != null && !deptMap.containsKey(e.getDepartmentId())) {
                deptMap.put(e.getDepartmentId(), HierarchyQueryHelper.departmentPathName(departmentMapper, e.getDepartmentId()));
            }
            if (e.getSubjectId() != null && !subMap.containsKey(e.getSubjectId())) {
                subMap.put(e.getSubjectId(), HierarchyQueryHelper.subjectPathName(subjectMapper, e.getSubjectId()));
            }
            if (e.getProjectId() != null && !projMap.containsKey(e.getProjectId())) {
                Project p = projectMapper.selectById(e.getProjectId());
                if (p != null) projMap.put(e.getProjectId(), p.getName());
            }
        }
        for (BudgetExecution e : list) {
            e.setDepartmentName(deptMap.get(e.getDepartmentId()));
            e.setSubjectName(subMap.get(e.getSubjectId()));
            e.setProjectName(e.getProjectId() != null ? projMap.get(e.getProjectId()) : null);
        }
    }
}
