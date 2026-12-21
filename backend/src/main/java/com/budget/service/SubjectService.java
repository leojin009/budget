package com.budget.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.budget.entity.Subject;
import com.budget.mapper.SubjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;

@Service
@RequiredArgsConstructor
public class SubjectService {

    private final SubjectMapper subjectMapper;

    public Page<Subject> page(int pageNum, int pageSize, String code, String name, String type) {
        LambdaQueryWrapper<Subject> q = new LambdaQueryWrapper<>();
        q.like(code != null && !code.isBlank(), Subject::getCode, code)
         .like(name != null && !name.isBlank(), Subject::getName, name)
         .eq(type != null && !type.isBlank(), Subject::getType, type)
         .orderByAsc(Subject::getSortOrder);
        return subjectMapper.selectPage(new Page<>(pageNum, pageSize), q);
    }

    public List<Subject> listAll() {
        return subjectMapper.selectList(new LambdaQueryWrapper<Subject>().orderByAsc(Subject::getSortOrder));
    }

    public List<Subject> listByType(String type) {
        return subjectMapper.selectList(
            new LambdaQueryWrapper<Subject>().eq(Subject::getType, type).eq(Subject::getEnabled, 1).orderByAsc(Subject::getSortOrder)
        );
    }

    public Subject getById(Long id) {
        return subjectMapper.selectById(id);
    }

    public void save(Subject subject) {
        normalizeSubject(subject);
        assertCodeUnique(subject);
        assertSubjectParentOk(subject);
        subjectMapper.insert(subject);
    }

    public void update(Subject subject) {
        normalizeSubject(subject);
        assertCodeUnique(subject);
        assertSubjectParentOk(subject);
        subjectMapper.updateById(subject);
    }

    public void deleteById(Long id) {
        long childCount = subjectMapper.selectCount(
            new LambdaQueryWrapper<Subject>().eq(Subject::getParentId, id)
        );
        if (childCount > 0) {
            throw new IllegalArgumentException("存在下级科目，无法删除");
        }
        subjectMapper.deleteById(id);
    }

    private static void normalizeSubject(Subject subject) {
        if (subject.getCode() != null) {
            subject.setCode(subject.getCode().trim());
        }
        if (subject.getName() != null) {
            subject.setName(subject.getName().trim());
        }
        if (subject.getParentId() == null) {
            subject.setParentId(0L);
        }
    }

    /** 科目编码全局唯一（与数据库 uk_code 一致），失败时给出明确提示 */
    private void assertCodeUnique(Subject subject) {
        if (subject.getCode() == null || subject.getCode().isEmpty()) {
            return;
        }
        LambdaQueryWrapper<Subject> q = new LambdaQueryWrapper<Subject>().eq(Subject::getCode, subject.getCode());
        if (subject.getId() != null) {
            q.ne(Subject::getId, subject.getId());
        }
        if (subjectMapper.selectCount(q) > 0) {
            throw new IllegalArgumentException("科目编码已存在，请使用其他编码");
        }
    }

    private void assertSubjectParentOk(Subject subject) {
        Long selfId = subject.getId();
        Long parentId = subject.getParentId();
        if (parentId == null || parentId == 0) {
            return;
        }
        if (selfId != null && selfId.equals(parentId)) {
            throw new IllegalArgumentException("上级科目不能为自身");
        }
        Subject parent = subjectMapper.selectById(parentId);
        if (parent == null) {
            throw new IllegalArgumentException("上级科目不存在");
        }
        if (!parent.getType().equals(subject.getType())) {
            throw new IllegalArgumentException("上级科目类型须与当前科目一致");
        }
        if (selfId != null && isDescendantSubject(selfId, parentId)) {
            throw new IllegalArgumentException("上级科目不能为当前科目的子科目");
        }
    }

    private boolean isDescendantSubject(Long ancestorId, Long possibleDescendantId) {
        Queue<Long> q = new ArrayDeque<>();
        q.add(ancestorId);
        while (!q.isEmpty()) {
            Long id = q.poll();
            var children = subjectMapper.selectList(
                new LambdaQueryWrapper<Subject>().eq(Subject::getParentId, id)
            );
            for (Subject c : children) {
                if (c.getId().equals(possibleDescendantId)) {
                    return true;
                }
                q.add(c.getId());
            }
        }
        return false;
    }
}
