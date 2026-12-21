package com.budget.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.budget.entity.Department;
import com.budget.mapper.DepartmentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.Queue;

@Service
@RequiredArgsConstructor
public class DepartmentService {

    private final DepartmentMapper departmentMapper;

    public Page<Department> page(int pageNum, int pageSize, String code, String name) {
        LambdaQueryWrapper<Department> q = new LambdaQueryWrapper<>();
        q.like(code != null && !code.isBlank(), Department::getCode, code)
         .like(name != null && !name.isBlank(), Department::getName, name)
         .orderByAsc(Department::getSortOrder);
        return departmentMapper.selectPage(new Page<>(pageNum, pageSize), q);
    }

    public java.util.List<Department> listAll() {
        return departmentMapper.selectList(
            new LambdaQueryWrapper<Department>().orderByAsc(Department::getSortOrder)
        );
    }

    public Department getById(Long id) {
        return departmentMapper.selectById(id);
    }

    public void save(Department department) {
        normalizeParent(department);
        assertDepartmentParentOk(null, department.getParentId());
        departmentMapper.insert(department);
    }

    public void update(Department department) {
        normalizeParent(department);
        assertDepartmentParentOk(department.getId(), department.getParentId());
        departmentMapper.updateById(department);
    }

    public void deleteById(Long id) {
        long childCount = departmentMapper.selectCount(
            new LambdaQueryWrapper<Department>().eq(Department::getParentId, id)
        );
        if (childCount > 0) {
            throw new IllegalArgumentException("存在下级部门，无法删除");
        }
        departmentMapper.deleteById(id);
    }

    private static void normalizeParent(Department department) {
        if (department.getParentId() == null) {
            department.setParentId(0L);
        }
    }

    /** 上级不能为自身，且不能为当前部门的子部门（避免环） */
    private void assertDepartmentParentOk(Long selfId, Long parentId) {
        if (parentId == null || parentId == 0) {
            return;
        }
        if (selfId != null && selfId.equals(parentId)) {
            throw new IllegalArgumentException("上级部门不能为自身");
        }
        if (selfId != null && isDescendantDepartment(selfId, parentId)) {
            throw new IllegalArgumentException("上级部门不能为当前部门的子部门");
        }
    }

    private boolean isDescendantDepartment(Long ancestorId, Long possibleDescendantId) {
        Queue<Long> q = new ArrayDeque<>();
        q.add(ancestorId);
        while (!q.isEmpty()) {
            Long id = q.poll();
            var children = departmentMapper.selectList(
                new LambdaQueryWrapper<Department>().eq(Department::getParentId, id)
            );
            for (Department c : children) {
                if (c.getId().equals(possibleDescendantId)) {
                    return true;
                }
                q.add(c.getId());
            }
        }
        return false;
    }
}
