package com.budget.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.budget.entity.Project;
import com.budget.mapper.ProjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectMapper projectMapper;

    public Page<Project> page(int pageNum, int pageSize, String code, String name) {
        LambdaQueryWrapper<Project> q = new LambdaQueryWrapper<>();
        q.like(code != null && !code.isBlank(), Project::getCode, code)
         .like(name != null && !name.isBlank(), Project::getName, name);
        return projectMapper.selectPage(new Page<>(pageNum, pageSize), q);
    }

    public List<Project> listAll() {
        return projectMapper.selectList(new LambdaQueryWrapper<>());
    }

    public Project getById(Long id) {
        return projectMapper.selectById(id);
    }

    public void save(Project project) {
        projectMapper.insert(project);
    }

    public void update(Project project) {
        projectMapper.updateById(project);
    }

    public void deleteById(Long id) {
        projectMapper.deleteById(id);
    }
}
