package com.budget.controller;

import com.budget.common.PageResult;
import com.budget.common.Result;
import com.budget.entity.Subject;
import com.budget.service.SubjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/subjects")
@RequiredArgsConstructor
public class SubjectController {

    private final SubjectService subjectService;

    @GetMapping
    public Result<PageResult<Subject>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String type) {
        var page = subjectService.page(pageNum, pageSize, code, name, type);
        return Result.ok(new PageResult<>(page.getTotal(), page.getRecords()));
    }

    @GetMapping("/list")
    public Result<List<Subject>> listAll() {
        return Result.ok(subjectService.listAll());
    }

    @GetMapping("/list-by-type")
    public Result<List<Subject>> listByType(@RequestParam String type) {
        return Result.ok(subjectService.listByType(type));
    }

    @GetMapping("/{id}")
    public Result<Subject> getById(@PathVariable Long id) {
        return Result.ok(subjectService.getById(id));
    }

    @PostMapping
    public Result<Void> save(@RequestBody Subject subject) {
        subjectService.save(subject);
        return Result.ok();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody Subject subject) {
        subject.setId(id);
        subjectService.update(subject);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        subjectService.deleteById(id);
        return Result.ok();
    }
}
