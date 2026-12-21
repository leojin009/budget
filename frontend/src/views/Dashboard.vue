<template>
  <div class="dashboard">
    <el-card class="filter-card" shadow="never">
      <el-form :inline="true">
        <el-form-item label="筛选部门">
          <el-tree-select
            v-model="filterDeptId"
            :data="deptTree"
            :props="treeProps"
            check-strictly
            clearable
            filterable
            placeholder="排行/费用含下级"
            style="width: 240px"
          />
        </el-form-item>
        <el-form-item label="费用科目">
          <el-tree-select
            v-model="filterSubjectId"
            :data="subjectTree"
            :props="treeProps"
            check-strictly
            clearable
            filterable
            placeholder="仅费用占比图"
            style="width: 240px"
          />
        </el-form-item>
      </el-form>
    </el-card>
    <div class="overview">
      <el-row :gutter="20">
        <el-col :span="8"><el-card shadow="hover"><template #header>总预算</template><div class="num">{{ overview.totalBudget?.toLocaleString() ?? '-' }}</div></el-card></el-col>
        <el-col :span="8"><el-card shadow="hover"><template #header>总执行</template><div class="num">{{ overview.totalActual?.toLocaleString() ?? '-' }}</div></el-card></el-col>
        <el-col :span="8"><el-card shadow="hover"><template #header>整体执行率</template><div class="num">{{ overview.executionRate != null ? overview.executionRate.toFixed(2) + '%' : '-' }}</div></el-card></el-col>
      </el-row>
    </div>
    <el-row :gutter="20" style="margin-top:20px">
      <el-col :span="12"><el-card><template #header>执行率趋势</template><div ref="trendRef" class="chart"></div></el-card></el-col>
      <el-col :span="12"><el-card><template #header>费用占比</template><div ref="pieRef" class="chart"></div></el-card></el-col>
    </el-row>
    <el-row :gutter="20" style="margin-top:20px">
      <el-col :span="24"><el-card><template #header>各部门执行率</template><div ref="barRef" class="chart bar"></div></el-card></el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import * as echarts from 'echarts'
import { getDashboardOverview, getDashboardTrend, getDashboardDepartmentRank, getDashboardExpenseStructure } from '@/api/dashboard'
import { getDepartmentList } from '@/api/department'
import { getSubjectList } from '@/api/subject'
import { listToTree } from '@/utils/tree'
import type { DepartmentRankVO, ExpenseStructureVO } from '@/api/report'

function flattenRank(nodes: DepartmentRankVO[]): DepartmentRankVO[] {
  const out: DepartmentRankVO[] = []
  for (const n of nodes) {
    out.push(n)
    if (n.children) out.push(...flattenRank(n.children))
  }
  return out
}

function flattenExpense(nodes: ExpenseStructureVO[]): ExpenseStructureVO[] {
  const out: ExpenseStructureVO[] = []
  for (const n of nodes) {
    out.push(n)
    if (n.children) out.push(...flattenExpense(n.children))
  }
  return out
}

const treeProps = { label: 'name', value: 'id', children: 'children' } as const

const year = ref(new Date().getFullYear())
const filterDeptId = ref<number | undefined>(undefined)
const filterSubjectId = ref<number | undefined>(undefined)
const deptFlat = ref<Awaited<ReturnType<typeof getDepartmentList>>>([])
const subjectFlat = ref<Awaited<ReturnType<typeof getSubjectList>>>([])
const deptTree = computed(() => listToTree(deptFlat.value))
const subjectTree = computed(() => listToTree(subjectFlat.value))

const overview = ref<{ totalBudget?: number; totalActual?: number; executionRate?: number }>({})
const trendRef = ref<HTMLElement>()
const pieRef = ref<HTMLElement>()
const barRef = ref<HTMLElement>()
let trendChart: echarts.ECharts | null = null
let pieChart: echarts.ECharts | null = null
let barChart: echarts.ECharts | null = null

async function loadOverview() {
  overview.value = await getDashboardOverview(year.value)
}

function disposeCharts() {
  trendChart?.dispose()
  pieChart?.dispose()
  barChart?.dispose()
  trendChart = pieChart = barChart = null
}

function flattenTree<T extends { children?: T[] }>(nodes: T[]): T[] {
  const out: T[] = []
  for (const n of nodes) {
    out.push(n)
    if (n.children?.length) out.push(...flattenTree(n.children))
  }
  return out
}

async function loadCharts() {
  disposeCharts()
  const [trendData, rankTree, expenseTree] = await Promise.all([
    getDashboardTrend(year.value),
    getDashboardDepartmentRank({
      year: year.value,
      departmentId: filterDeptId.value,
      subjectId: filterSubjectId.value,
    }),
    getDashboardExpenseStructure({ year: year.value, departmentId: filterDeptId.value, subjectId: filterSubjectId.value }),
  ])
  const rankData = flattenTree(rankTree)
  const expenseData = flattenTree(expenseTree)
  if (trendRef.value && trendData.length) {
    trendChart = echarts.init(trendRef.value)
    trendChart.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: trendData.map((d) => d.month + '月') },
      yAxis: { type: 'value', name: '执行率%', axisLabel: { formatter: '{value}%' } },
      series: [{ name: '执行率', type: 'line', data: trendData.map((d) => d.executionRate?.toFixed(2)), smooth: true }],
    })
  }
  if (pieRef.value && expenseData.length) {
    pieChart = echarts.init(pieRef.value)
    pieChart.setOption({
      tooltip: { trigger: 'item' },
      series: [{ type: 'pie', radius: '60%', data: expenseData.map((d) => ({ name: d.subjectName, value: d.amount })) }],
    })
  }
  if (barRef.value && rankData.length) {
    barChart = echarts.init(barRef.value)
    barChart.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: rankData.map((d) => d.departmentName), axisLabel: { rotate: 28, interval: 0 } },
      yAxis: { type: 'value', name: '执行率%', axisLabel: { formatter: '{value}%' } },
      series: [{ name: '执行率', type: 'bar', data: rankData.map((d) => d.executionRate?.toFixed(2)) }],
    })
  }
}

onMounted(async () => {
  deptFlat.value = await getDepartmentList()
  subjectFlat.value = await getSubjectList()
  await loadOverview()
  await loadCharts()
})

watch(year, () => {
  loadOverview()
  loadCharts()
})

watch([filterDeptId, filterSubjectId], () => {
  loadCharts()
})
</script>

<style scoped>
.dashboard { padding: 10px; }
.filter-card { margin-bottom: 16px; }
.num { font-size: 24px; font-weight: bold; color: #1e3a5f; }
.chart { height: 320px; }
.chart.bar { height: 360px; }
</style>
