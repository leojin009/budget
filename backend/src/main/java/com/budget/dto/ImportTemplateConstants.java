package com.budget.dto;

/**
 * 导入模板示例行备注；导入时若备注与此一致则跳过该行，避免误导入示例。
 */
public final class ImportTemplateConstants {

    public static final String SAMPLE_ROW_REMARK = "示例，导入前请删除本行";

    private ImportTemplateConstants() {
    }

    public static boolean isSkippedSampleRemark(String remark) {
        return remark != null && SAMPLE_ROW_REMARK.equals(remark.trim());
    }
}
