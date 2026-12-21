package com.budget.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.budget.dto.*;
import com.budget.entity.BudgetExecution;
import com.budget.entity.BudgetPlan;
import com.budget.entity.Department;
import com.budget.entity.Subject;
import com.budget.mapper.BudgetExecutionMapper;
import com.budget.mapper.BudgetPlanMapper;
import com.budget.mapper.DepartmentMapper;
import com.budget.mapper.SubjectMapper;
import com.budget.mapper.SysUserMapper;
import com.budget.util.HierarchyQueryHelper;
import com.budget.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final BudgetPlanMapper budgetPlanMapper;
    private final BudgetExecutionMapper executionMapper;
    private final DepartmentMapper departmentMapper;
    private final SubjectMapper subjectMapper;
    private final SysUserMapper userMapper;

    /* ==================== 公共：查询条件 ==================== */

    private void applyPlanTreeScope(LambdaQueryWrapper<BudgetPlan> q, Long deptFilter, Long queryDeptId, Long subjectId) {
        List<Long> deptIds = HierarchyQueryHelper.resolveDepartmentFilterIds(departmentMapper, deptFilter, queryDeptId);
        List<Long> subIds = subjectId != null ? HierarchyQueryHelper.subjectSubtreeIds(subjectMapper, subjectId) : null;
        if ((deptIds != null && deptIds.isEmpty()) || (subIds != null && subIds.isEmpty())) {
            q.apply("1=0");
            return;
        }
        if (deptIds != null) q.in(BudgetPlan::getDepartmentId, deptIds);
        if (subIds != null) q.in(BudgetPlan::getSubjectId, subIds);
    }

    private void applyExecutionTreeScope(LambdaQueryWrapper<BudgetExecution> q, Long deptFilter, Long queryDeptId, Long subjectId) {
        List<Long> deptIds = HierarchyQueryHelper.resolveDepartmentFilterIds(departmentMapper, deptFilter, queryDeptId);
        List<Long> subIds = subjectId != null ? HierarchyQueryHelper.subjectSubtreeIds(subjectMapper, subjectId) : null;
        if ((deptIds != null && deptIds.isEmpty()) || (subIds != null && subIds.isEmpty())) {
            q.apply("1=0");
            return;
        }
        if (deptIds != null) q.in(BudgetExecution::getDepartmentId, deptIds);
        if (subIds != null) q.in(BudgetExecution::getSubjectId, subIds);
    }

    private void applyDataScopeDeptSubtree(LambdaQueryWrapper<BudgetPlan> q, Long deptFilter) {
        if (deptFilter == null) return;
        List<Long> ids = HierarchyQueryHelper.departmentSubtreeIds(departmentMapper, deptFilter);
        if (ids.isEmpty()) q.apply("1=0");
        else q.in(BudgetPlan::getDepartmentId, ids);
    }

    private void applyDataScopeDeptSubtreeExec(LambdaQueryWrapper<BudgetExecution> q, Long deptFilter) {
        if (deptFilter == null) return;
        List<Long> ids = HierarchyQueryHelper.departmentSubtreeIds(departmentMapper, deptFilter);
        if (ids.isEmpty()) q.apply("1=0");
        else q.in(BudgetExecution::getDepartmentId, ids);
    }

    /* ==================== 公共：部门树构建 ==================== */

    private record DeptTreeCtx(
            Map<Long, List<Long>> childrenByParent,
            List<Long> rootIds,
            Map<Long, Department> byId,
            Set<Long> scopedIds
    ) {}

    private DeptTreeCtx buildDeptTree(Long deptFilter, Long departmentId) {
        List<Long> scopeList = HierarchyQueryHelper.resolveDepartmentFilterIds(departmentMapper, deptFilter, departmentId);
        List<Department> allDept = departmentMapper.selectList(new LambdaQueryWrapper<>());
        Map<Long, Department> byId = new HashMap<>();
        for (Department d : allDept) {
            if (d.getId() != null) byId.put(d.getId(), d);
        }
        Set<Long> scopedIds = scopeList != null ? new HashSet<>(scopeList) : new HashSet<>(byId.keySet());

        Map<Long, List<Long>> childrenByParent = new HashMap<>();
        List<Long> rootIds = new ArrayList<>();
        for (Long id : scopedIds) {
            if (byId.get(id) == null) continue;
            Long ep = findEffectiveParent(id, scopedIds, byId);
            if (ep == null) rootIds.add(id);
            else childrenByParent.computeIfAbsent(ep, k -> new ArrayList<>()).add(id);
        }
        rootIds.sort((a, b) -> compareDept(a, b, byId));
        return new DeptTreeCtx(childrenByParent, rootIds, byId, scopedIds);
    }

    private static Long findEffectiveParent(Long id, Set<Long> scopedIds, Map<Long, ? extends Object> byId) {
        Object raw = byId.get(id);
        if (raw == null) return null;
        Long pid = extractParentId(raw);
        while (pid != null && pid != 0) {
            if (scopedIds.contains(pid)) return pid;
            Object p = byId.get(pid);
            if (p == null) break;
            pid = extractParentId(p);
        }
        return null;
    }

    private static Long extractParentId(Object entity) {
        if (entity instanceof Department d) return d.getParentId();
        if (entity instanceof Subject s) return s.getParentId();
        return null;
    }

    private static int compareDept(Long a, Long b, Map<Long, Department> byId) {
        Department da = byId.get(a), db = byId.get(b);
        int sa = da != null && da.getSortOrder() != null ? da.getSortOrder() : 0;
        int sb = db != null && db.getSortOrder() != null ? db.getSortOrder() : 0;
        if (sa != sb) return Integer.compare(sa, sb);
        String na = da != null && da.getName() != null ? da.getName() : "";
        String nb = db != null && db.getName() != null ? db.getName() : "";
        return na.compareTo(nb);
    }

    private static Long findEffectiveSubjectParent(Long id, Set<Long> scopedIds, Map<Long, Subject> byId) {
        Subject s = byId.get(id);
        if (s == null) return null;
        Long pid = s.getParentId();
        while (pid != null && pid != 0) {
            if (scopedIds.contains(pid)) return pid;
            Subject p = byId.get(pid);
            if (p == null) break;
            pid = p.getParentId();
        }
        return null;
    }

    private static int compareSubj(Long a, Long b, Map<Long, Subject> byId) {
        Subject sa = byId.get(a), sb = byId.get(b);
        int oa = sa != null && sa.getSortOrder() != null ? sa.getSortOrder() : 0;
        int ob = sb != null && sb.getSortOrder() != null ? sb.getSortOrder() : 0;
        if (oa != ob) return Integer.compare(oa, ob);
        String na = sa != null && sa.getName() != null ? sa.getName() : "";
        String nb = sb != null && sb.getName() != null ? sb.getName() : "";
        return na.compareTo(nb);
    }

    /* ==================== 公共：DFS 汇总 ==================== */

    private static void rollupSingle(Long id, Map<Long, List<Long>> childrenByParent,
                                     Map<Long, BigDecimal> direct, Map<Long, BigDecimal> rolled) {
        BigDecimal val = direct.getOrDefault(id, BigDecimal.ZERO);
        for (Long cid : childrenByParent.getOrDefault(id, Collections.emptyList())) {
            rollupSingle(cid, childrenByParent, direct, rolled);
            val = val.add(rolled.get(cid));
        }
        rolled.put(id, val);
    }

    private static void rollupDouble(Long id, Map<Long, List<Long>> childrenByParent,
                                     Map<Long, BigDecimal> directA, Map<Long, BigDecimal> directB,
                                     Map<Long, BigDecimal> rolledA, Map<Long, BigDecimal> rolledB) {
        BigDecimal a = directA.getOrDefault(id, BigDecimal.ZERO);
        BigDecimal b = directB.getOrDefault(id, BigDecimal.ZERO);
        for (Long cid : childrenByParent.getOrDefault(id, Collections.emptyList())) {
            rollupDouble(cid, childrenByParent, directA, directB, rolledA, rolledB);
            a = a.add(rolledA.get(cid));
            b = b.add(rolledB.get(cid));
        }
        rolledA.put(id, a);
        rolledB.put(id, b);
    }

    /** 按科目维度 DFS 汇总：rolled[id] = direct[id] + Σ rolled[child] (每个科目分别累加) */
    private static void rollupSubjectMap(Long id, Map<Long, List<Long>> childrenByParent,
                                         Map<Long, Map<Long, BigDecimal>> direct,
                                         Map<Long, Map<Long, BigDecimal>> rolled) {
        Map<Long, BigDecimal> mine = new HashMap<>(direct.getOrDefault(id, Collections.emptyMap()));
        for (Long cid : childrenByParent.getOrDefault(id, Collections.emptyList())) {
            rollupSubjectMap(cid, childrenByParent, direct, rolled);
            for (var e : rolled.getOrDefault(cid, Collections.emptyMap()).entrySet()) {
                mine.merge(e.getKey(), e.getValue(), BigDecimal::add);
            }
        }
        rolled.put(id, mine);
    }

    private static BigDecimal rate(BigDecimal actual, BigDecimal budget) {
        if (budget.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
        return actual.divide(budget, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100));
    }

    private String deptName(Long id, Map<Long, Department> byId) {
        Department d = byId.get(id);
        return d != null && d.getName() != null ? d.getName() : "";
    }

    private String subjName(Long id, Map<Long, Subject> byId) {
        Subject s = byId.get(id);
        return s != null && s.getName() != null ? s.getName() : "";
    }

    private Map<Long, String> loadSubjectNames() {
        Map<Long, String> map = new HashMap<>();
        for (Subject s : subjectMapper.selectList(new LambdaQueryWrapper<>())) {
            if (s.getId() != null) map.put(s.getId(), s.getName() != null ? s.getName() : "");
        }
        return map;
    }

    /** 沿 parentId 向上找到最顶层祖先 */
    private static Long climbToRoot(Long id, Map<Long, ? extends Object> byId) {
        Long cur = id;
        while (cur != null) {
            Object entity = byId.get(cur);
            if (entity == null) break;
            Long pid = extractParentId(entity);
            if (pid == null || pid == 0) return cur;
            cur = pid;
        }
        return id;
    }

    /* ==================== 公共：为指定部门构建科目子树 ==================== */

    /**
     * 收集 leafSubjectIds 及其所有祖先，构建科目层级树结构，返回 rootIds + childrenByParent。
     */
    private record SubjTreeInfo(List<Long> rootIds, Map<Long, List<Long>> childrenByParent, Set<Long> allIds) {}

    private SubjTreeInfo buildLocalSubjectTree(Set<Long> leafSubjectIds, Map<Long, Subject> subjById) {
        Set<Long> allIds = new HashSet<>(leafSubjectIds);
        for (Long sid : leafSubjectIds) {
            Long cur = sid;
            while (cur != null) {
                Subject s = subjById.get(cur);
                if (s == null) break;
                Long pid = s.getParentId();
                if (pid == null || pid == 0) break;
                allIds.add(pid);
                cur = pid;
            }
        }
        Map<Long, List<Long>> childrenByParent = new HashMap<>();
        List<Long> rootIds = new ArrayList<>();
        for (Long id : allIds) {
            Long ep = findEffectiveSubjectParent(id, allIds, subjById);
            if (ep == null) rootIds.add(id);
            else childrenByParent.computeIfAbsent(ep, k -> new ArrayList<>()).add(id);
        }
        rootIds.sort((a, b) -> compareSubj(a, b, subjById));
        return new SubjTreeInfo(rootIds, childrenByParent, allIds);
    }

    /* ==================== 1. 预算汇总（部门树 > 科目树） ==================== */

    public List<BudgetSummaryVO> budgetSummary(
            Integer year, Integer month, Long departmentId, Long subjectId, String budgetType) {
        Long deptFilter = SecurityUtil.getDepartmentFilterForDataScope(userMapper);
        var q = new LambdaQueryWrapper<BudgetPlan>();
        q.eq(year != null, BudgetPlan::getBudgetYear, year)
         .eq(month != null, BudgetPlan::getBudgetMonth, month)
         .eq(budgetType != null && !budgetType.isBlank(), BudgetPlan::getBudgetType, budgetType);
        applyPlanTreeScope(q, deptFilter, departmentId, subjectId);
        List<BudgetPlan> plans = budgetPlanMapper.selectList(q);

        Map<Long, Subject> subjById = new HashMap<>();
        for (Subject s : subjectMapper.selectList(new LambdaQueryWrapper<>())) {
            if (s.getId() != null) subjById.put(s.getId(), s);
        }

        Map<Long, Map<Long, BigDecimal>> amtByDS = new HashMap<>();
        for (BudgetPlan p : plans) {
            BigDecimal amt = p.getAmount() != null ? p.getAmount() : BigDecimal.ZERO;
            amtByDS.computeIfAbsent(p.getDepartmentId(), k -> new HashMap<>())
                   .merge(p.getSubjectId(), amt, BigDecimal::add);
        }

        DeptTreeCtx deptCtx = buildDeptTree(deptFilter, departmentId);
        List<BudgetSummaryVO> forest = new ArrayList<>();
        for (Long rootId : deptCtx.rootIds) {
            forest.add(buildSummaryDeptNode(rootId, deptCtx, amtByDS, subjById));
        }
        return forest;
    }

    private BudgetSummaryVO buildSummaryDeptNode(Long deptId, DeptTreeCtx deptCtx,
            Map<Long, Map<Long, BigDecimal>> amtByDS, Map<Long, Subject> subjById) {
        Map<Long, BigDecimal> ownSubjects = amtByDS.getOrDefault(deptId, Collections.emptyMap());
        List<BudgetSummaryVO> subjNodes = buildSummarySubjectTree(deptId, ownSubjects, subjById);

        List<Long> childDeptIds = new ArrayList<>(deptCtx.childrenByParent.getOrDefault(deptId, Collections.emptyList()));
        childDeptIds.sort((a, b) -> compareDept(a, b, deptCtx.byId));
        List<BudgetSummaryVO> childDeptNodes = new ArrayList<>();
        for (Long childId : childDeptIds) {
            childDeptNodes.add(buildSummaryDeptNode(childId, deptCtx, amtByDS, subjById));
        }

        BigDecimal ownTotal = BigDecimal.ZERO;
        for (BigDecimal v : ownSubjects.values()) ownTotal = ownTotal.add(v);
        BigDecimal childTotal = BigDecimal.ZERO;
        for (BudgetSummaryVO cd : childDeptNodes) childTotal = childTotal.add(cd.getTotalAmount() != null ? cd.getTotalAmount() : BigDecimal.ZERO);

        BudgetSummaryVO node = new BudgetSummaryVO();
        node.setNodeType("dept");
        node.setNodeId("d_" + deptId);
        node.setName(deptName(deptId, deptCtx.byId));
        node.setDepartmentId(deptId);
        node.setDepartmentName(deptName(deptId, deptCtx.byId));
        node.setTotalAmount(ownTotal.add(childTotal));

        List<BudgetSummaryVO> children = new ArrayList<>();
        children.addAll(subjNodes);
        children.addAll(childDeptNodes);
        node.setChildren(children.isEmpty() ? null : children);
        return node;
    }

    private List<BudgetSummaryVO> buildSummarySubjectTree(Long deptId,
            Map<Long, BigDecimal> ownSubjects, Map<Long, Subject> subjById) {
        if (ownSubjects.isEmpty()) return Collections.emptyList();
        SubjTreeInfo sti = buildLocalSubjectTree(ownSubjects.keySet(), subjById);
        Map<Long, BigDecimal> rolled = new HashMap<>();
        for (Long id : sti.allIds) rolled.put(id, BigDecimal.ZERO);
        for (Long root : sti.rootIds) rollupSingle(root, sti.childrenByParent, ownSubjects, rolled);

        List<BudgetSummaryVO> result = new ArrayList<>();
        for (Long rootId : sti.rootIds) {
            result.add(buildSummarySubjectNode(deptId, rootId, sti, rolled, subjById));
        }
        return result;
    }

    private BudgetSummaryVO buildSummarySubjectNode(Long deptId, Long subjId,
            SubjTreeInfo sti, Map<Long, BigDecimal> rolled, Map<Long, Subject> subjById) {
        List<Long> childIds = new ArrayList<>(sti.childrenByParent.getOrDefault(subjId, Collections.emptyList()));
        childIds.sort((a, b) -> compareSubj(a, b, subjById));
        List<BudgetSummaryVO> childVos = new ArrayList<>();
        for (Long cid : childIds) {
            childVos.add(buildSummarySubjectNode(deptId, cid, sti, rolled, subjById));
        }
        BudgetSummaryVO v = new BudgetSummaryVO();
        v.setNodeType("subject");
        v.setNodeId("d_" + deptId + "_s_" + subjId);
        v.setName(subjName(subjId, subjById));
        v.setSubjectId(subjId);
        v.setSubjectName(subjName(subjId, subjById));
        v.setTotalAmount(rolled.getOrDefault(subjId, BigDecimal.ZERO));
        v.setChildren(childVos.isEmpty() ? null : childVos);
        return v;
    }

    /* ==================== 2. 预算 vs 实际（部门树 > 科目树） ==================== */

    public List<BudgetVsActualVO> budgetVsActual(
            Integer year, Integer month, Long departmentId, Long subjectId) {
        Long deptFilter = SecurityUtil.getDepartmentFilterForDataScope(userMapper);
        var planQ = new LambdaQueryWrapper<BudgetPlan>();
        planQ.eq(year != null, BudgetPlan::getBudgetYear, year).eq(month != null, BudgetPlan::getBudgetMonth, month);
        applyPlanTreeScope(planQ, deptFilter, departmentId, subjectId);
        List<BudgetPlan> plans = budgetPlanMapper.selectList(planQ);

        var execQ = new LambdaQueryWrapper<BudgetExecution>();
        execQ.eq(year != null, BudgetExecution::getExecYear, year).eq(month != null, BudgetExecution::getExecMonth, month);
        applyExecutionTreeScope(execQ, deptFilter, departmentId, subjectId);
        List<BudgetExecution> execs = executionMapper.selectList(execQ);

        Map<Long, Subject> subjById = new HashMap<>();
        for (Subject s : subjectMapper.selectList(new LambdaQueryWrapper<>())) {
            if (s.getId() != null) subjById.put(s.getId(), s);
        }

        Map<Long, Map<Long, BigDecimal>> budgetByDS = new HashMap<>();
        for (BudgetPlan p : plans) {
            BigDecimal amt = p.getAmount() != null ? p.getAmount() : BigDecimal.ZERO;
            budgetByDS.computeIfAbsent(p.getDepartmentId(), k -> new HashMap<>())
                      .merge(p.getSubjectId(), amt, BigDecimal::add);
        }
        Map<Long, Map<Long, BigDecimal>> actualByDS = new HashMap<>();
        for (BudgetExecution e : execs) {
            BigDecimal amt = e.getActualAmount() != null ? e.getActualAmount() : BigDecimal.ZERO;
            actualByDS.computeIfAbsent(e.getDepartmentId(), k -> new HashMap<>())
                      .merge(e.getSubjectId(), amt, BigDecimal::add);
        }

        DeptTreeCtx deptCtx = buildDeptTree(deptFilter, departmentId);
        List<BudgetVsActualVO> forest = new ArrayList<>();
        for (Long rootId : deptCtx.rootIds) {
            forest.add(buildVsDeptNode(rootId, deptCtx, budgetByDS, actualByDS, subjById));
        }
        return forest;
    }

    private BudgetVsActualVO buildVsDeptNode(Long deptId, DeptTreeCtx deptCtx,
            Map<Long, Map<Long, BigDecimal>> budgetByDS, Map<Long, Map<Long, BigDecimal>> actualByDS,
            Map<Long, Subject> subjById) {
        Map<Long, BigDecimal> ownBudget = budgetByDS.getOrDefault(deptId, Collections.emptyMap());
        Map<Long, BigDecimal> ownActual = actualByDS.getOrDefault(deptId, Collections.emptyMap());
        List<BudgetVsActualVO> subjNodes = buildVsSubjectTree(deptId, ownBudget, ownActual, subjById);

        List<Long> childDeptIds = new ArrayList<>(deptCtx.childrenByParent.getOrDefault(deptId, Collections.emptyList()));
        childDeptIds.sort((a, b) -> compareDept(a, b, deptCtx.byId));
        List<BudgetVsActualVO> childDeptNodes = new ArrayList<>();
        for (Long childId : childDeptIds) {
            childDeptNodes.add(buildVsDeptNode(childId, deptCtx, budgetByDS, actualByDS, subjById));
        }

        BigDecimal ownB = BigDecimal.ZERO, ownA = BigDecimal.ZERO;
        for (BigDecimal v : ownBudget.values()) ownB = ownB.add(v);
        for (BigDecimal v : ownActual.values()) ownA = ownA.add(v);
        BigDecimal childB = BigDecimal.ZERO, childA = BigDecimal.ZERO;
        for (BudgetVsActualVO cd : childDeptNodes) {
            childB = childB.add(cd.getBudgetAmount() != null ? cd.getBudgetAmount() : BigDecimal.ZERO);
            childA = childA.add(cd.getActualAmount() != null ? cd.getActualAmount() : BigDecimal.ZERO);
        }
        BigDecimal totalB = ownB.add(childB), totalA = ownA.add(childA);

        BudgetVsActualVO node = new BudgetVsActualVO();
        node.setNodeType("dept");
        node.setNodeId("d_" + deptId);
        node.setName(deptName(deptId, deptCtx.byId));
        node.setDepartmentId(deptId);
        node.setDepartmentName(deptName(deptId, deptCtx.byId));
        node.setBudgetAmount(totalB);
        node.setActualAmount(totalA);
        node.setExecutionRate(rate(totalA, totalB));
        node.setVarianceAmount(totalA.subtract(totalB));
        node.setVarianceRate(totalB.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO
                : totalA.subtract(totalB).divide(totalB, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)));

        List<BudgetVsActualVO> children = new ArrayList<>();
        children.addAll(subjNodes);
        children.addAll(childDeptNodes);
        node.setChildren(children.isEmpty() ? null : children);
        return node;
    }

    private List<BudgetVsActualVO> buildVsSubjectTree(Long deptId,
            Map<Long, BigDecimal> ownBudget, Map<Long, BigDecimal> ownActual, Map<Long, Subject> subjById) {
        Set<Long> allLeafs = new HashSet<>();
        allLeafs.addAll(ownBudget.keySet());
        allLeafs.addAll(ownActual.keySet());
        if (allLeafs.isEmpty()) return Collections.emptyList();

        SubjTreeInfo sti = buildLocalSubjectTree(allLeafs, subjById);
        Map<Long, BigDecimal> rolledB = new HashMap<>(), rolledA = new HashMap<>();
        for (Long id : sti.allIds) { rolledB.put(id, BigDecimal.ZERO); rolledA.put(id, BigDecimal.ZERO); }
        for (Long root : sti.rootIds) {
            rollupSingle(root, sti.childrenByParent, ownBudget, rolledB);
            rollupSingle(root, sti.childrenByParent, ownActual, rolledA);
        }

        List<BudgetVsActualVO> result = new ArrayList<>();
        for (Long rootId : sti.rootIds) {
            result.add(buildVsSubjectNode(deptId, rootId, sti, rolledB, rolledA, subjById));
        }
        return result;
    }

    private BudgetVsActualVO buildVsSubjectNode(Long deptId, Long subjId,
            SubjTreeInfo sti, Map<Long, BigDecimal> rolledB, Map<Long, BigDecimal> rolledA,
            Map<Long, Subject> subjById) {
        List<Long> childIds = new ArrayList<>(sti.childrenByParent.getOrDefault(subjId, Collections.emptyList()));
        childIds.sort((a, b) -> compareSubj(a, b, subjById));
        List<BudgetVsActualVO> childVos = new ArrayList<>();
        for (Long cid : childIds) {
            childVos.add(buildVsSubjectNode(deptId, cid, sti, rolledB, rolledA, subjById));
        }
        BigDecimal b = rolledB.getOrDefault(subjId, BigDecimal.ZERO);
        BigDecimal a = rolledA.getOrDefault(subjId, BigDecimal.ZERO);
        BudgetVsActualVO v = new BudgetVsActualVO();
        v.setNodeType("subject");
        v.setNodeId("d_" + deptId + "_s_" + subjId);
        v.setName(subjName(subjId, subjById));
        v.setSubjectId(subjId);
        v.setSubjectName(subjName(subjId, subjById));
        v.setBudgetAmount(b);
        v.setActualAmount(a);
        v.setExecutionRate(rate(a, b));
        v.setVarianceAmount(a.subtract(b));
        v.setVarianceRate(b.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO
                : a.subtract(b).divide(b, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)));
        v.setChildren(childVos.isEmpty() ? null : childVos);
        return v;
    }

    /* ==================== 3. 部门执行排行 ==================== */

    public List<DepartmentRankVO> departmentRank(Integer year, Integer month, Long departmentId, Long subjectId) {
        Long deptFilter = SecurityUtil.getDepartmentFilterForDataScope(userMapper);
        var planQ = new LambdaQueryWrapper<BudgetPlan>();
        planQ.eq(year != null, BudgetPlan::getBudgetYear, year)
             .eq(month != null, BudgetPlan::getBudgetMonth, month);
        applyPlanTreeScope(planQ, deptFilter, departmentId, subjectId);
        List<BudgetPlan> plans = budgetPlanMapper.selectList(planQ);

        var execQ = new LambdaQueryWrapper<BudgetExecution>();
        execQ.eq(year != null, BudgetExecution::getExecYear, year).eq(month != null, BudgetExecution::getExecMonth, month);
        applyExecutionTreeScope(execQ, deptFilter, departmentId, subjectId);
        List<BudgetExecution> execs = executionMapper.selectList(execQ);

        Map<Long, BigDecimal> directBudget = new HashMap<>();
        for (BudgetPlan p : plans) {
            directBudget.merge(p.getDepartmentId(), p.getAmount() != null ? p.getAmount() : BigDecimal.ZERO, BigDecimal::add);
        }
        Map<Long, BigDecimal> directActual = new HashMap<>();
        for (BudgetExecution e : execs) {
            directActual.merge(e.getDepartmentId(), e.getActualAmount() != null ? e.getActualAmount() : BigDecimal.ZERO, BigDecimal::add);
        }

        DeptTreeCtx ctx = buildDeptTree(deptFilter, departmentId);
        Map<Long, BigDecimal> rollB = new HashMap<>(), rollA = new HashMap<>();
        for (Long id : ctx.scopedIds) { rollB.put(id, BigDecimal.ZERO); rollA.put(id, BigDecimal.ZERO); }
        for (Long root : ctx.rootIds) rollupDouble(root, ctx.childrenByParent, directBudget, directActual, rollB, rollA);

        List<DepartmentRankVO> forest = new ArrayList<>();
        for (Long rootId : ctx.rootIds) {
            forest.add(buildRankSubtree(rootId, ctx, rollB, rollA));
        }
        forest.sort(Comparator.comparing(DepartmentRankVO::getExecutionRate).reversed());
        for (int i = 0; i < forest.size(); i++) {
            forest.get(i).setRank(i + 1);
        }
        return forest;
    }

    private DepartmentRankVO buildRankSubtree(Long id, DeptTreeCtx ctx,
                                               Map<Long, BigDecimal> rollB, Map<Long, BigDecimal> rollA) {
        List<Long> childIds = new ArrayList<>(ctx.childrenByParent.getOrDefault(id, Collections.emptyList()));
        childIds.sort((a, b) -> compareDept(a, b, ctx.byId));
        List<DepartmentRankVO> childVos = new ArrayList<>();
        for (Long cid : childIds) {
            childVos.add(buildRankSubtree(cid, ctx, rollB, rollA));
        }
        BigDecimal tb = rollB.getOrDefault(id, BigDecimal.ZERO);
        BigDecimal ta = rollA.getOrDefault(id, BigDecimal.ZERO);
        DepartmentRankVO v = new DepartmentRankVO();
        v.setDepartmentId(id);
        v.setDepartmentName(deptName(id, ctx.byId));
        v.setTotalBudget(tb);
        v.setTotalActual(ta);
        v.setExecutionRate(rate(ta, tb));
        v.setRank(null);
        v.setChildren(childVos.isEmpty() ? null : childVos);
        return v;
    }

    /* ==================== 4. 费用结构分析 ==================== */

    public List<ExpenseStructureVO> expenseStructure(
            Integer year, Integer month, Long departmentId, Long subjectId) {
        Long deptFilter = SecurityUtil.getDepartmentFilterForDataScope(userMapper);
        var execQ = new LambdaQueryWrapper<BudgetExecution>();
        execQ.eq(year != null, BudgetExecution::getExecYear, year).eq(month != null, BudgetExecution::getExecMonth, month);
        applyExecutionTreeScope(execQ, deptFilter, departmentId, subjectId);
        List<BudgetExecution> execs = executionMapper.selectList(execQ);

        Map<Long, BigDecimal> directAmount = new HashMap<>();
        for (BudgetExecution e : execs) {
            Subject s = subjectMapper.selectById(e.getSubjectId());
            if (s != null && "EXPENSE".equals(s.getType())) {
                directAmount.merge(e.getSubjectId(),
                        e.getActualAmount() != null ? e.getActualAmount() : BigDecimal.ZERO, BigDecimal::add);
            }
        }

        List<Subject> allSubj = subjectMapper.selectList(new LambdaQueryWrapper<>());
        Map<Long, Subject> byId = new HashMap<>();
        for (Subject s : allSubj) {
            if (s.getId() != null) byId.put(s.getId(), s);
        }

        Set<Long> relevantIds = new HashSet<>(directAmount.keySet());
        for (Long leafId : new ArrayList<>(directAmount.keySet())) {
            Long cur = leafId;
            while (cur != null && cur != 0) {
                Subject s = byId.get(cur);
                if (s == null) break;
                Long pid = s.getParentId();
                if (pid == null || pid == 0) break;
                relevantIds.add(pid);
                cur = pid;
            }
        }

        Set<Long> scopedIds;
        if (subjectId != null) {
            Set<Long> subtree = new HashSet<>(HierarchyQueryHelper.subjectSubtreeIds(subjectMapper, subjectId));
            scopedIds = new HashSet<>();
            for (Long id : relevantIds) {
                if (subtree.contains(id)) scopedIds.add(id);
            }
        } else {
            scopedIds = relevantIds;
        }

        Map<Long, List<Long>> childrenByParent = new HashMap<>();
        List<Long> rootIds = new ArrayList<>();
        for (Long id : scopedIds) {
            if (byId.get(id) == null) continue;
            Long ep = findEffectiveSubjectParent(id, scopedIds, byId);
            if (ep == null) rootIds.add(id);
            else childrenByParent.computeIfAbsent(ep, k -> new ArrayList<>()).add(id);
        }

        Map<Long, BigDecimal> rolled = new HashMap<>();
        for (Long id : scopedIds) rolled.put(id, BigDecimal.ZERO);
        for (Long root : rootIds) rollupSingle(root, childrenByParent, directAmount, rolled);

        BigDecimal grandTotal = BigDecimal.ZERO;
        for (Long root : rootIds) grandTotal = grandTotal.add(rolled.getOrDefault(root, BigDecimal.ZERO));

        rootIds.sort((a, b) -> compareSubj(a, b, byId));
        final BigDecimal gt = grandTotal;
        List<ExpenseStructureVO> forest = new ArrayList<>();
        for (Long rootId : rootIds) {
            forest.add(buildExpenseSubtree(rootId, childrenByParent, rolled, byId, gt));
        }
        forest.sort(Comparator.comparing(ExpenseStructureVO::getAmount).reversed());
        return forest;
    }

    private ExpenseStructureVO buildExpenseSubtree(Long id, Map<Long, List<Long>> childrenByParent,
                                                    Map<Long, BigDecimal> rolled,
                                                    Map<Long, Subject> byId, BigDecimal grandTotal) {
        List<Long> childIds = new ArrayList<>(childrenByParent.getOrDefault(id, Collections.emptyList()));
        childIds.sort((a, b) -> compareSubj(a, b, byId));
        List<ExpenseStructureVO> childVos = new ArrayList<>();
        for (Long cid : childIds) {
            childVos.add(buildExpenseSubtree(cid, childrenByParent, rolled, byId, grandTotal));
        }
        BigDecimal amt = rolled.getOrDefault(id, BigDecimal.ZERO);
        ExpenseStructureVO v = new ExpenseStructureVO();
        v.setSubjectId(id);
        v.setSubjectName(subjName(id, byId));
        v.setType("EXPENSE");
        v.setAmount(amt);
        v.setPercentage(grandTotal.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO
                : amt.divide(grandTotal, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)));
        v.setChildren(childVos.isEmpty() ? null : childVos);
        return v;
    }

    /* ==================== Dashboard ==================== */

    public DashboardOverviewVO dashboardOverview(Integer year) {
        Long deptFilter = SecurityUtil.getDepartmentFilterForDataScope(userMapper);
        var planQ = new LambdaQueryWrapper<BudgetPlan>();
        planQ.eq(BudgetPlan::getBudgetYear, year);
        applyDataScopeDeptSubtree(planQ, deptFilter);
        BigDecimal totalBudget = budgetPlanMapper.selectList(planQ).stream()
            .map(BudgetPlan::getAmount).reduce(BigDecimal.ZERO, (a, b) -> a.add(b != null ? b : BigDecimal.ZERO));
        var execQ = new LambdaQueryWrapper<BudgetExecution>();
        execQ.eq(BudgetExecution::getExecYear, year);
        applyDataScopeDeptSubtreeExec(execQ, deptFilter);
        BigDecimal totalActual = executionMapper.selectList(execQ).stream()
            .map(BudgetExecution::getActualAmount).reduce(BigDecimal.ZERO, (a, b) -> a.add(b != null ? b : BigDecimal.ZERO));
        DashboardOverviewVO v = new DashboardOverviewVO();
        v.setTotalBudget(totalBudget);
        v.setTotalActual(totalActual);
        v.setExecutionRate(rate(totalActual, totalBudget));
        return v;
    }

    public List<DashboardTrendVO> dashboardTrend(Integer year) {
        Long deptFilter = SecurityUtil.getDepartmentFilterForDataScope(userMapper);
        List<DashboardTrendVO> list = new ArrayList<>();
        for (int m = 1; m <= 12; m++) {
            var planQ = new LambdaQueryWrapper<BudgetPlan>();
            planQ.eq(BudgetPlan::getBudgetYear, year).eq(BudgetPlan::getBudgetMonth, m);
            applyDataScopeDeptSubtree(planQ, deptFilter);
            BigDecimal budget = budgetPlanMapper.selectList(planQ).stream().map(BudgetPlan::getAmount)
                    .reduce(BigDecimal.ZERO, (a, b) -> a.add(b != null ? b : BigDecimal.ZERO));
            var execQ = new LambdaQueryWrapper<BudgetExecution>();
            execQ.eq(BudgetExecution::getExecYear, year).eq(BudgetExecution::getExecMonth, m);
            applyDataScopeDeptSubtreeExec(execQ, deptFilter);
            BigDecimal actual = executionMapper.selectList(execQ).stream().map(BudgetExecution::getActualAmount)
                    .reduce(BigDecimal.ZERO, (a, b) -> a.add(b != null ? b : BigDecimal.ZERO));
            DashboardTrendVO v = new DashboardTrendVO();
            v.setYear(year);
            v.setMonth(m);
            v.setExecutionRate(rate(actual, budget));
            list.add(v);
        }
        return list;
    }
}
