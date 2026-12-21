package com.budget.service;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.budget.dto.BudgetPlanImportRow;
import com.budget.dto.ImportResultVO;
import com.budget.dto.ImportTemplateConstants;
import com.budget.entity.BudgetPlan;
import com.budget.entity.Project;
import com.budget.mapper.BudgetPlanMapper;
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
public class BudgetPlanService {

    private final BudgetPlanMapper budgetPlanMapper;
    private final DepartmentMapper departmentMapper;
    private final SubjectMapper subjectMapper;
    private final ProjectMapper projectMapper;
    private final SysUserMapper userMapper;

    public Page<BudgetPlan> page(int pageNum, int pageSize, Integer year, Integer month,
                                 Long departmentId, Long subjectId, String budgetType) {
        Long deptFilter = SecurityUtil.getDepartmentFilterForDataScope(userMapper);
        List<Long> deptIds = HierarchyQueryHelper.resolveDepartmentFilterIds(departmentMapper, deptFilter, departmentId);
        List<Long> subIds = subjectId != null ? HierarchyQueryHelper.subjectSubtreeIds(subjectMapper, subjectId) : null;
        LambdaQueryWrapper<BudgetPlan> q = new LambdaQueryWrapper<>();
        q.eq(year != null, BudgetPlan::getBudgetYear, year)
         .eq(month != null, BudgetPlan::getBudgetMonth, month)
         .eq(budgetType != null && !budgetType.isBlank(), BudgetPlan::getBudgetType, budgetType)
         .orderByDesc(BudgetPlan::getBudgetYear, BudgetPlan::getBudgetMonth);
        boolean noMatch = (deptIds != null && deptIds.isEmpty()) || (subIds != null && subIds.isEmpty());
        if (noMatch) {
            q.apply("1=0");
        } else {
            if (deptIds != null) {
                q.in(BudgetPlan::getDepartmentId, deptIds);
            }
            if (subIds != null) {
                q.in(BudgetPlan::getSubjectId, subIds);
            }
        }
        Page<BudgetPlan> page = budgetPlanMapper.selectPage(new Page<>(pageNum, pageSize), q);
        fillNames(page.getRecords());
        return page;
    }

    public BudgetPlan getById(Long id) {
        BudgetPlan p = budgetPlanMapper.selectById(id);
        if (p != null) fillNames(List.of(p));
        return p;
    }

    public void save(BudgetPlan plan) {
        validatePlan(plan);
        Long uid = SecurityUtil.getCurrentUserId();
        Long deptFilter = SecurityUtil.getDepartmentFilterForDataScope(userMapper);
        if (deptFilter != null && !deptFilter.equals(plan.getDepartmentId())) {
            throw new RuntimeException("部门填报人只能填报本部门预算");
        }
        plan.setCreatedBy(uid);
        budgetPlanMapper.insert(plan);
    }

    public void update(BudgetPlan plan) {
        validatePlan(plan);
        Long deptFilter = SecurityUtil.getDepartmentFilterForDataScope(userMapper);
        if (deptFilter != null) {
            BudgetPlan existing = budgetPlanMapper.selectById(plan.getId());
            if (existing == null || !existing.getDepartmentId().equals(deptFilter)) {
                throw new RuntimeException("无权限修改");
            }
        }
        budgetPlanMapper.updateById(plan);
    }

    public void deleteById(Long id) {
        Long deptFilter = SecurityUtil.getDepartmentFilterForDataScope(userMapper);
        if (deptFilter != null) {
            BudgetPlan existing = budgetPlanMapper.selectById(id);
            if (existing == null || !existing.getDepartmentId().equals(deptFilter)) {
                throw new RuntimeException("无权限删除");
            }
        }
        budgetPlanMapper.deleteById(id);
    }

    public void writeImportTemplate(OutputStream out) {
        BudgetPlanImportRow sample = new BudgetPlanImportRow();
        sample.setBudgetYear(2025);
        sample.setBudgetMonth(null);
        sample.setDepartmentPath("销售部 / 销售一部");
        sample.setSubjectPath("费用类 / 办公费用");
        sample.setProjectName("项目A");
        sample.setBudgetType("费用");
        sample.setAmount(new BigDecimal("12000.00"));
        sample.setRemark(ImportTemplateConstants.SAMPLE_ROW_REMARK);
        EasyExcel.write(out, BudgetPlanImportRow.class).sheet("预算编制").doWrite(List.of(sample));
    }

    public ImportResultVO importFromExcel(InputStream in) throws IOException {
        List<BudgetPlanImportRow> rows = EasyExcel.read(in).head(BudgetPlanImportRow.class).sheet().doReadSync();
        if (rows.size() > 5000) {
            throw new RuntimeException("单次最多导入 5000 行");
        }
        Map<String, Long> deptMap = HierarchyQueryHelper.departmentPathToIdMap(departmentMapper);
        Map<String, Long> subMap = HierarchyQueryHelper.subjectPathToIdMap(subjectMapper);
        Map<String, Long> projByName = buildUniqueProjectNameMap();
        ImportResultVO vo = new ImportResultVO(0, 0, new ArrayList<>());
        int excelRow = 2;
        for (BudgetPlanImportRow r : rows) {
            if (ImportTemplateConstants.isSkippedSampleRemark(r.getRemark())) {
                excelRow++;
                continue;
            }
            if (isPlanImportRowEmpty(r)) {
                excelRow++;
                continue;
            }
            try {
                save(toBudgetPlanFromImport(r, deptMap, subMap, projByName));
                vo.setSuccess(vo.getSuccess() + 1);
            } catch (RuntimeException e) {
                vo.setFail(vo.getFail() + 1);
                vo.getErrors().add("第" + excelRow + "行：" + e.getMessage());
            }
            excelRow++;
        }
        return vo;
    }

    private static boolean isPlanImportRowEmpty(BudgetPlanImportRow r) {
        if (r == null) {
            return true;
        }
        return r.getBudgetYear() == null
            && r.getBudgetMonth() == null
            && blank(r.getDepartmentPath())
            && blank(r.getSubjectPath())
            && blank(r.getProjectName())
            && blank(r.getBudgetType())
            && r.getAmount() == null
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

    private BudgetPlan toBudgetPlanFromImport(
        BudgetPlanImportRow r,
        Map<String, Long> deptMap,
        Map<String, Long> subMap,
        Map<String, Long> projByName
    ) {
        if (r.getBudgetYear() == null) {
            throw new RuntimeException("预算年度不能为空");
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
        String bt = normalizeBudgetType(r.getBudgetType());
        if (bt == null) {
            throw new RuntimeException("预算类型无效，请填：收入/成本/费用 或 INCOME/COST/EXPENSE");
        }
        if (r.getAmount() == null || r.getAmount().signum() < 0) {
            throw new RuntimeException("预算金额须为非负数");
        }
        Long projId = null;
        if (!blank(r.getProjectName())) {
            String pn = r.getProjectName().trim();
            projId = projByName.get(pn);
            if (projId == null) {
                throw new RuntimeException("未找到项目「" + pn + "」");
            }
        }
        BudgetPlan p = new BudgetPlan();
        p.setBudgetYear(r.getBudgetYear());
        p.setBudgetMonth(r.getBudgetMonth());
        p.setDepartmentId(deptId);
        p.setSubjectId(subId);
        p.setProjectId(projId);
        p.setBudgetType(bt);
        p.setAmount(r.getAmount());
        p.setRemark(blank(r.getRemark()) ? null : r.getRemark().trim());
        return p;
    }

    private static String normalizeBudgetType(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String t = raw.trim();
        String u = t.toUpperCase();
        if (u.equals("INCOME") || t.contains("收入")) {
            return "INCOME";
        }
        if (u.equals("COST") || t.contains("成本")) {
            return "COST";
        }
        if (u.equals("EXPENSE") || t.contains("费用")) {
            return "EXPENSE";
        }
        return null;
    }

    private void validatePlan(BudgetPlan plan) {
        if (plan.getBudgetYear() == null) throw new RuntimeException("年度不能为空");
        if (plan.getDepartmentId() == null) throw new RuntimeException("部门不能为空");
        if (plan.getSubjectId() == null) throw new RuntimeException("科目不能为空");
        if (plan.getBudgetType() == null || plan.getBudgetType().isBlank()) throw new RuntimeException("预算类型不能为空");
        if (plan.getAmount() == null || plan.getAmount().signum() < 0) throw new RuntimeException("金额不能为空或负数");
    }

    private void fillNames(List<BudgetPlan> list) {
        if (list == null || list.isEmpty()) return;
        List<Long> deptIds = list.stream().map(BudgetPlan::getDepartmentId).distinct().toList();
        List<Long> subIds = list.stream().map(BudgetPlan::getSubjectId).distinct().toList();
        List<Long> projIds = list.stream().map(BudgetPlan::getProjectId).filter(java.util.Objects::nonNull).distinct().toList();
        Map<Long, String> deptMap = new HashMap<>();
        Map<Long, String> subMap = new HashMap<>();
        Map<Long, String> projMap = new HashMap<>();
        for (Long id : deptIds) {
            deptMap.put(id, HierarchyQueryHelper.departmentPathName(departmentMapper, id));
        }
        for (Long id : subIds) {
            subMap.put(id, HierarchyQueryHelper.subjectPathName(subjectMapper, id));
        }
        for (Long id : projIds) {
            Project p = projectMapper.selectById(id);
            if (p != null) projMap.put(id, p.getName());
        }
        for (BudgetPlan p : list) {
            p.setDepartmentName(deptMap.get(p.getDepartmentId()));
            p.setSubjectName(subMap.get(p.getSubjectId()));
            p.setProjectName(p.getProjectId() != null ? projMap.get(p.getProjectId()) : null);
        }
    }
}
