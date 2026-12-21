<template>
  <div class="page">
    <el-card>
      <el-form :inline="true" class="query-form global-filters">
        <el-form-item label="部门">
          <el-tree-select
            v-model="filterDeptId"
            :data="deptTree"
            :props="treeProps"
            check-strictly
            clearable
            filterable
            placeholder="含下级"
            style="width: 220px"
          />
        </el-form-item>
        <el-form-item label="科目">
          <el-tree-select
            v-model="filterSubjectId"
            :data="subjectTree"
            :props="treeProps"
            check-strictly
            clearable
            filterable
            placeholder="含下级"
            style="width: 220px"
          />
        </el-form-item>
      </el-form>
      <el-tabs v-model="activeTab">
        <!-- 预算汇总表：部门树 > 科目树 -->
        <el-tab-pane label="预算汇总表" name="summary">
          <el-form :inline="true" class="query-form">
            <el-form-item label="年度"><el-input-number v-model="reportYear" :min="2020" /></el-form-item>
            <el-form-item label="月份"><el-select v-model="reportMonth" placeholder="全部" clearable style="width: 100px"><el-option v-for="m in 12" :key="m" :label="m + '月'" :value="m" /></el-select></el-form-item>
            <el-form-item label="类型"><el-select v-model="reportType" placeholder="全部" clearable style="width: 100px"><el-option label="收入" value="INCOME" /><el-option label="成本" value="COST" /><el-option label="费用" value="EXPENSE" /></el-select></el-form-item>
            <el-form-item><el-button type="primary" @click="loadSummary">查询</el-button><el-button @click="exportSummary">导出Excel</el-button></el-form-item>
          </el-form>
          <el-table
            :data="summaryList"
            :row-key="(row: BudgetSummaryVO) => row.nodeId || String(row.departmentId)"
            border stripe default-expand-all
            :tree-props="{ children: 'children' }"
            :row-class-name="summaryRowClass"
          >
            <el-table-column prop="name" label="名称" min-width="300" show-overflow-tooltip />
            <el-table-column label="金额" align="right" min-width="140">
              <template #default="{ row }">{{ fmtAmt(row.totalAmount) }}</template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- 预算 vs 实际：部门树 > 科目树 -->
        <el-tab-pane label="预算 vs 实际" name="vs">
          <el-form :inline="true" class="query-form">
            <el-form-item label="年度"><el-input-number v-model="reportYear" :min="2020" /></el-form-item>
            <el-form-item label="月份"><el-select v-model="reportMonth" placeholder="全部" clearable style="width: 100px"><el-option v-for="m in 12" :key="m" :label="m + '月'" :value="m" /></el-select></el-form-item>
            <el-form-item><el-button type="primary" @click="loadVs">查询</el-button><el-button @click="exportVs">导出Excel</el-button><el-button @click="exportVsPdf">导出PDF</el-button></el-form-item>
          </el-form>
          <el-table
            :data="vsList"
            :row-key="(row: BudgetVsActualVO) => row.nodeId || String(row.departmentId)"
            border stripe default-expand-all
            :tree-props="{ children: 'children' }"
            :row-class-name="vsRowClass"
          >
            <el-table-column prop="name" label="名称" min-width="300" show-overflow-tooltip />
            <el-table-column label="预算" align="right" min-width="120">
              <template #default="{ row }">{{ fmtAmt(row.budgetAmount) }}</template>
            </el-table-column>
            <el-table-column label="实际" align="right" min-width="120">
              <template #default="{ row }">{{ fmtAmt(row.actualAmount) }}</template>
            </el-table-column>
            <el-table-column label="执行率%" width="100" align="right">
              <template #default="{ row }">{{ fmtRate(row.executionRate) }}</template>
            </el-table-column>
            <el-table-column label="差异额" align="right" min-width="120">
              <template #default="{ row }">{{ fmtAmt(row.varianceAmount) }}</template>
            </el-table-column>
            <el-table-column label="差异率%" width="100" align="right">
              <template #default="{ row }">{{ fmtRate(row.varianceRate) }}</template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- 部门执行排行：树形 -->
        <el-tab-pane label="部门执行排行" name="rank">
          <el-form :inline="true" class="query-form">
            <el-form-item label="年度"><el-input-number v-model="reportYear" :min="2020" /></el-form-item>
            <el-form-item label="月份"><el-select v-model="reportMonth" placeholder="全部" clearable style="width: 100px"><el-option v-for="m in 12" :key="m" :label="m + '月'" :value="m" /></el-select></el-form-item>
            <el-form-item><el-button type="primary" @click="loadRank">查询</el-button><el-button @click="exportRank">导出Excel</el-button></el-form-item>
          </el-form>
          <el-table
            :data="rankList"
            :row-key="(row: DepartmentRankVO) => row.departmentId"
            border stripe default-expand-all
            :tree-props="{ children: 'children' }"
          >
            <el-table-column prop="departmentName" label="部门" min-width="240" show-overflow-tooltip />
            <el-table-column prop="rank" label="排名" width="70" align="center">
              <template #default="{ row }">{{ row.rank ?? '' }}</template>
            </el-table-column>
            <el-table-column label="预算合计" align="right"><template #default="{ row }">{{ fmtAmt(row.totalBudget) }}</template></el-table-column>
            <el-table-column label="实际合计" align="right"><template #default="{ row }">{{ fmtAmt(row.totalActual) }}</template></el-table-column>
            <el-table-column label="执行率%" width="100" align="right">
              <template #default="{ row }">{{ fmtRate(row.executionRate) }}</template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- 费用结构分析：树形 -->
        <el-tab-pane label="费用结构分析" name="expense">
          <el-form :inline="true" class="query-form">
            <el-form-item label="年度"><el-input-number v-model="reportYear" :min="2020" /></el-form-item>
            <el-form-item label="月份"><el-select v-model="reportMonth" placeholder="全部" clearable style="width: 100px"><el-option v-for="m in 12" :key="m" :label="m + '月'" :value="m" /></el-select></el-form-item>
            <el-form-item><el-button type="primary" @click="loadExpense">查询</el-button><el-button @click="exportExpense">导出Excel</el-button></el-form-item>
          </el-form>
          <el-table
            :data="expenseList"
            :row-key="(row: ExpenseStructureVO) => row.subjectId"
            border stripe default-expand-all
            :tree-props="{ children: 'children' }"
          >
            <el-table-column prop="subjectName" label="科目" min-width="260" show-overflow-tooltip />
            <el-table-column label="金额" align="right"><template #default="{ row }">{{ fmtAmt(row.amount) }}</template></el-table-column>
            <el-table-column label="占比%" width="100" align="right">
              <template #default="{ row }">{{ fmtRate(row.percentage) }}</template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { getBudgetSummary, getBudgetVsActual, getDepartmentRank, getExpenseStructure, type BudgetSummaryVO, type BudgetVsActualVO, type DepartmentRankVO, type ExpenseStructureVO } from '@/api/report'
import { downloadExport } from '@/api/exportApi'
import { getDepartmentList } from '@/api/department'
import { getSubjectList } from '@/api/subject'
import { listToTree } from '@/utils/tree'

const treeProps = { label: 'name', value: 'id', children: 'children' } as const

const activeTab = ref('summary')
const reportYear = ref(new Date().getFullYear())
const reportMonth = ref<number | undefined>(undefined)
const reportType = ref('')
const filterDeptId = ref<number | undefined>(undefined)
const filterSubjectId = ref<number | undefined>(undefined)

const deptFlat = ref<Awaited<ReturnType<typeof getDepartmentList>>>([])
const subjectFlat = ref<Awaited<ReturnType<typeof getSubjectList>>>([])
const deptTree = computed(() => listToTree(deptFlat.value))
const subjectTree = computed(() => listToTree(subjectFlat.value))

function fmtAmt(v: number | null | undefined) {
  if (v == null) return '-'
  return v.toLocaleString()
}
function fmtRate(v: number | null | undefined) {
  if (v == null) return '-'
  return v.toFixed(2)
}

function summaryRowClass({ row }: { row: BudgetSummaryVO }) {
  return row.nodeType === 'dept' ? 'dept-row' : 'subject-row'
}
function vsRowClass({ row }: { row: BudgetVsActualVO }) {
  return row.nodeType === 'dept' ? 'dept-row' : 'subject-row'
}

const summaryList = ref<BudgetSummaryVO[]>([])
const vsList = ref<BudgetVsActualVO[]>([])
const rankList = ref<DepartmentRankVO[]>([])
const expenseList = ref<ExpenseStructureVO[]>([])

const commonReportParams = () => ({
  year: reportYear.value,
  month: reportMonth.value ?? undefined,
  departmentId: filterDeptId.value,
  subjectId: filterSubjectId.value,
})

async function loadSummary() { summaryList.value = await getBudgetSummary({ ...commonReportParams(), budgetType: reportType.value || undefined }) }
async function loadVs() { vsList.value = await getBudgetVsActual(commonReportParams()) }
async function loadRank() { rankList.value = await getDepartmentRank(commonReportParams()) }
async function loadExpense() { expenseList.value = await getExpenseStructure(commonReportParams()) }

watch([filterDeptId, filterSubjectId], () => {
  void Promise.all([loadSummary(), loadVs(), loadRank(), loadExpense()])
})

function buildExportParams(extra: Record<string, string | number | undefined>) {
  const p = commonReportParams()
  const o: Record<string, string | number> = { year: p.year!, month: p.month ?? '' }
  if (p.departmentId != null) o.departmentId = p.departmentId
  if (p.subjectId != null) o.subjectId = p.subjectId
  Object.assign(o, extra)
  return o
}

function exportSummary() { downloadExport('/export/budget-summary', buildExportParams({ budgetType: reportType.value || '' }), '预算汇总表.xlsx').then(() => ElMessage.success('导出成功')).catch((e: any) => ElMessage.error(e?.message || '导出失败')) }
function exportVs() { downloadExport('/export/budget-vs-actual', buildExportParams({}), '预算实际对比表.xlsx').then(() => ElMessage.success('导出成功')).catch((e: any) => ElMessage.error(e?.message || '导出失败')) }
function exportVsPdf() { downloadExport('/export/budget-vs-actual/pdf', buildExportParams({}), '预算实际对比.pdf').then(() => ElMessage.success('导出成功')).catch((e: any) => ElMessage.error(e?.message || '导出失败')) }
function exportRank() { downloadExport('/export/department-rank', buildExportParams({}), '部门执行排行.xlsx').then(() => ElMessage.success('导出成功')).catch((e: any) => ElMessage.error(e?.message || '导出失败')) }
function exportExpense() { downloadExport('/export/expense-structure', buildExportParams({}), '费用结构分析.xlsx').then(() => ElMessage.success('导出成功')).catch((e: any) => ElMessage.error(e?.message || '导出失败')) }

onMounted(async () => {
  deptFlat.value = await getDepartmentList()
  subjectFlat.value = await getSubjectList()
  loadSummary(); loadVs(); loadRank(); loadExpense()
})
</script>

<style scoped>
.query-form { margin-bottom: 16px; }
.global-filters { padding-bottom: 8px; border-bottom: 1px solid var(--el-border-color-lighter); margin-bottom: 16px; }
</style>

<style>
.el-table .dept-row {
  font-weight: 600;
  background-color: #f0f7ff !important;
}
.el-table .subject-row {
  color: var(--el-text-color-regular);
}
</style>
