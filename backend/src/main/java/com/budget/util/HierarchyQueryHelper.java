package com.budget.util;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.budget.entity.Department;
import com.budget.entity.Subject;
import com.budget.mapper.DepartmentMapper;
import com.budget.mapper.SubjectMapper;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 部门/科目树形数据：子树 ID 集合、数据权限与查询条件合并、完整路径名称。
 */
public final class HierarchyQueryHelper {

    private HierarchyQueryHelper() {
    }

    public static List<Long> departmentSubtreeIds(DepartmentMapper mapper, Long rootId) {
        if (rootId == null) {
            return List.of();
        }
        List<Long> out = new ArrayList<>();
        ArrayDeque<Long> q = new ArrayDeque<>();
        q.add(rootId);
        while (!q.isEmpty()) {
            Long id = q.poll();
            out.add(id);
            List<Department> children = mapper.selectList(
                new LambdaQueryWrapper<Department>().eq(Department::getParentId, id)
            );
            for (Department c : children) {
                q.add(c.getId());
            }
        }
        return out;
    }

    public static List<Long> subjectSubtreeIds(SubjectMapper mapper, Long rootId) {
        if (rootId == null) {
            return List.of();
        }
        List<Long> out = new ArrayList<>();
        ArrayDeque<Long> q = new ArrayDeque<>();
        q.add(rootId);
        while (!q.isEmpty()) {
            Long id = q.poll();
            out.add(id);
            List<Subject> children = mapper.selectList(
                new LambdaQueryWrapper<Subject>().eq(Subject::getParentId, id)
            );
            for (Subject c : children) {
                q.add(c.getId());
            }
        }
        return out;
    }

    /**
     * 合并数据权限部门子树与查询选中的部门子树（交集）。null 表示不按部门过滤。
     */
    public static List<Long> resolveDepartmentFilterIds(
        DepartmentMapper mapper, Long dataScopeDeptId, Long queryDeptId
    ) {
        List<Long> merged = null;
        if (dataScopeDeptId != null) {
            merged = new ArrayList<>(departmentSubtreeIds(mapper, dataScopeDeptId));
        }
        if (queryDeptId != null) {
            List<Long> qIds = departmentSubtreeIds(mapper, queryDeptId);
            if (merged == null) {
                merged = new ArrayList<>(qIds);
            } else {
                Set<Long> qSet = new HashSet<>(qIds);
                merged.removeIf(id -> !qSet.contains(id));
            }
        }
        return merged;
    }

    public static String departmentPathName(DepartmentMapper mapper, Long id) {
        if (id == null) {
            return null;
        }
        LinkedList<String> parts = new LinkedList<>();
        Long cur = id;
        Set<Long> seen = new HashSet<>();
        while (cur != null && cur != 0) {
            if (!seen.add(cur)) {
                break;
            }
            Department d = mapper.selectById(cur);
            if (d == null) {
                break;
            }
            parts.addFirst(d.getName());
            Long pid = d.getParentId();
            cur = (pid != null && pid != 0) ? pid : null;
        }
        return parts.isEmpty() ? null : String.join(" / ", parts);
    }

    public static String subjectPathName(SubjectMapper mapper, Long id) {
        if (id == null) {
            return null;
        }
        LinkedList<String> parts = new LinkedList<>();
        Long cur = id;
        Set<Long> seen = new HashSet<>();
        while (cur != null && cur != 0) {
            if (!seen.add(cur)) {
                break;
            }
            Subject s = mapper.selectById(cur);
            if (s == null) {
                break;
            }
            parts.addFirst(s.getName());
            Long pid = s.getParentId();
            cur = (pid != null && pid != 0) ? pid : null;
        }
        return parts.isEmpty() ? null : String.join(" / ", parts);
    }

    /** 全表部门：完整路径名 → id，与列表展示路径格式一致（用于 Excel 导入）。 */
    public static Map<String, Long> departmentPathToIdMap(DepartmentMapper mapper) {
        List<Department> all = mapper.selectList(new LambdaQueryWrapper<>());
        Map<String, Long> out = new HashMap<>();
        for (Department d : all) {
            String path = departmentPathName(mapper, d.getId());
            if (path != null && !path.isBlank()) {
                out.putIfAbsent(path.trim(), d.getId());
            }
        }
        return out;
    }

    /** 全表科目：完整路径名 → id。 */
    public static Map<String, Long> subjectPathToIdMap(SubjectMapper mapper) {
        List<Subject> all = mapper.selectList(new LambdaQueryWrapper<>());
        Map<String, Long> out = new HashMap<>();
        for (Subject s : all) {
            String path = subjectPathName(mapper, s.getId());
            if (path != null && !path.isBlank()) {
                out.putIfAbsent(path.trim(), s.getId());
            }
        }
        return out;
    }

    public static boolean isSubjectLeaf(SubjectMapper mapper, Long subjectId) {
        if (subjectId == null) {
            return false;
        }
        Long cnt = mapper.selectCount(new LambdaQueryWrapper<Subject>().eq(Subject::getParentId, subjectId));
        return cnt == null || cnt == 0;
    }
}
