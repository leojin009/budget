package com.budget.controller;

import com.budget.common.PageResult;
import com.budget.common.Result;
import com.budget.dto.ImportResultVO;
import com.budget.entity.BudgetExecution;
import com.budget.service.BudgetExecutionService;
import jakarta.servlet.http.HttpServletResponse;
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
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/budget-executions")
@RequiredArgsConstructor
public class BudgetExecutionController {

    private final BudgetExecutionService executionService;

    @GetMapping
    public Result<PageResult<BudgetExecution>> page(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long subjectId) {
        var page = executionService.page(pageNum, pageSize, year, month, departmentId, subjectId);
        return Result.ok(new PageResult<>(page.getTotal(), page.getRecords()));
    }

    @GetMapping("/{id}")
    public Result<BudgetExecution> getById(@PathVariable Long id) {
        return Result.ok(executionService.getById(id));
    }

    @PostMapping
    public Result<Void> save(@RequestBody BudgetExecution execution) {
        executionService.save(execution);
        return Result.ok();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody BudgetExecution execution) {
        execution.setId(id);
        executionService.update(execution);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        executionService.deleteById(id);
        return Result.ok();
    }

    @GetMapping("/import/template")
    public void importTemplate(HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        String filename = URLEncoder.encode("预算执行导入模板.xlsx", StandardCharsets.UTF_8);
        response.setHeader("Content-Disposition", "attachment; filename=" + filename);
        executionService.writeImportTemplate(response.getOutputStream());
    }

    @PostMapping("/import")
    public Result<ImportResultVO> importExcel(@RequestParam("file") MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            return Result.fail(400, "请选择文件");
        }
        return Result.ok(executionService.importFromExcel(file.getInputStream()));
    }
}
