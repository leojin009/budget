<template>
  <div class="page">
    <el-card>
      <el-form :inline="true" class="query-form">
        <el-form-item label="年度"><el-input-number v-model="query.year" :min="2020" :max="2030" clearable /></el-form-item>
        <el-form-item label="月份"><el-select v-model="query.month" placeholder="月份" clearable style="width: 100px"><el-option v-for="m in 12" :key="m" :label="m + '月'" :value="m" /></el-select></el-form-item>
        <el-form-item label="部门">
          <el-tree-select
            v-model="query.departmentId"
            :data="deptTree"
            :props="treeProps"
            :current-node-key="query.departmentId"
            :default-expanded-keys="queryDeptExpandedKeys"
            check-strictly
            clearable
            filterable
            placeholder="含下级"
            style="width: 220px"
            popper-class="query-dept-tree-popper"
            @visible-change="(visible) => handleTreeVisibleChange(visible, query.departmentId, deptFlat, queryDeptExpandedKeys, '.query-dept-tree-popper')"
          />
        </el-form-item>
        <el-form-item label="科目">
          <el-tree-select
            v-model="query.subjectId"
            :data="subjectTreeForQuery"
            :props="treeProps"
            :current-node-key="query.subjectId"
            :default-expanded-keys="querySubjectExpandedKeys"
            check-strictly
            clearable
            filterable
            placeholder="含下级"
            style="width: 220px"
            popper-class="query-subject-tree-popper"
            @visible-change="(visible) => handleTreeVisibleChange(visible, query.subjectId, subjectFlat, querySubjectExpandedKeys, '.query-subject-tree-popper')"
          />
        </el-form-item>
        <el-form-item label="类型"><el-select v-model="query.budgetType" placeholder="类型" clearable style="width: 100px"><el-option label="收入" value="INCOME" /><el-option label="成本" value="COST" /><el-option label="费用" value="EXPENSE" /></el-select></el-form-item>
        <el-form-item>
          <el-button type="primary" @click="load">查询</el-button>
          <el-button @click="openEdit()">新增</el-button>
          <el-button @click="onDownloadImportTemplate">下载导入模板</el-button>
          <el-upload class="inline-upload" :show-file-list="false" accept=".xlsx,.xls" :http-request="onImportExcel">
            <el-button type="success">导入 Excel</el-button>
          </el-upload>
        </el-form-item>
      </el-form>
      <el-table :data="list" border stripe>
        <el-table-column prop="budgetYear" label="年度" width="80" />
        <el-table-column prop="budgetMonth" label="月份" width="80"><template #default="{ row }">{{ row.budgetMonth ?? '全年' }}</template></el-table-column>
        <el-table-column prop="departmentName" label="部门" min-width="200" show-overflow-tooltip />
        <el-table-column prop="subjectName" label="科目" min-width="200" show-overflow-tooltip />
        <el-table-column prop="budgetType" label="类型" width="80"><template #default="{ row }">{{ typeMap[row.budgetType] }}</template></el-table-column>
        <el-table-column prop="amount" label="预算金额" width="120" align="right"><template #default="{ row }">{{ row.amount?.toLocaleString() }}</template></el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }"><el-button link type="primary" @click="openEdit(row)">编辑</el-button><el-button link type="danger" @click="handleDelete(row)">删除</el-button></template>
        </el-table-column>
      </el-table>
      <el-pagination v-model:current-page="pageNum" v-model:page-size="pageSize" :total="total" layout="total, sizes, prev, pager, next" @current-change="load" @size-change="load" />
    </el-card>
    <el-dialog v-model="dialogVisible" title="预算编制" width="560px" @close="formRef?.resetFields()">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100">
        <el-form-item label="年度" prop="budgetYear"><el-input-number v-model="form.budgetYear" :min="2020" :max="2030" /></el-form-item>
        <el-form-item label="月份" prop="budgetMonth"><el-select v-model="form.budgetMonth" placeholder="选填为全年" clearable style="width: 100%"><el-option v-for="m in 12" :key="m" :label="m + '月'" :value="m" /></el-select></el-form-item>
        <el-form-item label="部门" prop="departmentId">
          <el-tree-select
            v-model="form.departmentId"
            :data="deptTree"
            :props="treeProps"
            :current-node-key="form.departmentId"
            :default-expanded-keys="formDeptExpandedKeys"
            check-strictly
            filterable
            placeholder="选择部门"
            style="width: 100%"
            popper-class="form-dept-tree-popper"
            @visible-change="(visible) => handleTreeVisibleChange(visible, form.departmentId, deptFlat, formDeptExpandedKeys, '.form-dept-tree-popper')"
          />
        </el-form-item>
        <el-form-item label="科目" prop="subjectId">
          <el-tree-select
            v-model="form.subjectId"
            :data="subjectTreeLeafOnly"
            :props="treeProps"
            :current-node-key="form.subjectId"
            :default-expanded-keys="formSubjectExpandedKeys"
            check-strictly
            filterable
            placeholder="选择末级科目"
            style="width: 100%"
            popper-class="form-subject-tree-popper"
            @visible-change="(visible) => handleTreeVisibleChange(visible, form.subjectId, subjectFlat, formSubjectExpandedKeys, '.form-subject-tree-popper')"
          />
        </el-form-item>
        <el-form-item label="项目"><el-select v-model="form.projectId" placeholder="选填" clearable filterable><el-option v-for="p in projects" :key="p.id" :label="p.name" :value="p.id" /></el-select></el-form-item>
        <el-form-item label="预算类型" prop="budgetType"><el-select v-model="form.budgetType"><el-option label="收入" value="INCOME" /><el-option label="成本" value="COST" /><el-option label="费用" value="EXPENSE" /></el-select></el-form-item>
        <el-form-item label="金额" prop="amount"><el-input-number v-model="form.amount" :min="0" :precision="2" style="width:100%" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" /></el-form-item>
      </el-form>
      <template #footer><el-button @click="dialogVisible = false">取消</el-button><el-button type="primary" @click="submit">确定</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, nextTick, type Ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { getDepartmentList } from '@/api/department'
import { getSubjectList } from '@/api/subject'
import { getProjectList } from '@/api/project'
import type { UploadRequestOptions } from 'element-plus'
import {
  getBudgetPlanPage,
  createBudgetPlan,
  updateBudgetPlan,
  deleteBudgetPlan,
  downloadBudgetPlanImportTemplate,
  importBudgetPlans,
  type BudgetPlan,
} from '@/api/budgetPlan'
import type { Department } from '@/api/department'
import type { Subject } from '@/api/subject'
import { listToTree, leafSubjectsOnly, disableNonLeafNodes } from '@/utils/tree'
import type { Project } from '@/api/project'

const treeProps = { label: 'name', value: 'id', children: 'children' } as const

const typeMap: Record<string, string> = { INCOME: '收入', COST: '成本', EXPENSE: '费用' }
const deptFlat = ref<Department[]>([])
const subjectFlat = ref<Subject[]>([])
const projects = ref<Project[]>([])
const deptTree = computed(() => listToTree(deptFlat.value))
const subjectTreeForQuery = computed(() => listToTree(subjectFlat.value))
const subjectTreeLeafOnly = computed(() => disableNonLeafNodes(listToTree(subjectFlat.value)))
type TreeKey = string | number
const queryDeptExpandedKeys = ref<TreeKey[]>([])
const querySubjectExpandedKeys = ref<TreeKey[]>([])
const formDeptExpandedKeys = ref<TreeKey[]>([])
const formSubjectExpandedKeys = ref<TreeKey[]>([])

const list = ref<BudgetPlan[]>([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const query = reactive<{ year?: number; month?: number; departmentId?: number; subjectId?: number; budgetType?: string }>({ year: new Date().getFullYear() })
const dialogVisible = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<BudgetPlan>({ budgetYear: new Date().getFullYear(), departmentId: 0, subjectId: 0, budgetType: 'EXPENSE', amount: 0 })
const rules: FormRules = { budgetYear: [{ required: true }], departmentId: [{ required: true }], subjectId: [{ required: true }], budgetType: [{ required: true }], amount: [{ required: true }] }

function getExpandKeys(flat: { id?: TreeKey; parentId?: TreeKey | null }[], currentId: TreeKey): TreeKey[] {
  const parentMap = new Map<string, TreeKey>()
  for (const row of flat) {
    if (row.id != null && row.parentId != null) parentMap.set(String(row.id), row.parentId)
  }
  const keys: TreeKey[] = []
  let cursor = parentMap.get(String(currentId))
  while (cursor != null && cursor !== 0 && cursor !== '0') {
    keys.push(cursor)
    cursor = parentMap.get(String(cursor))
  }
  const ancestors = keys.reverse()
  return [...ancestors, currentId]
}

function scrollCurrentNodeIntoView(popperSelector: string) {
  const currentNodeEl = document.querySelector(`${popperSelector} .el-tree-node.is-current`) as HTMLElement | null
  currentNodeEl?.scrollIntoView({ block: 'center' })
}

function handleTreeVisibleChange(
  visible: boolean,
  selectedId: TreeKey | undefined,
  flatList: { id?: TreeKey; parentId?: TreeKey | null }[],
  expandedKeysRef: Ref<TreeKey[]>,
  popperSelector: string
) {
  if (!visible || selectedId == null) return
  expandedKeysRef.value = getExpandKeys(flatList, selectedId)
  nextTick(() => { scrollCurrentNodeIntoView(popperSelector) })
}

function syncFormTreeExpandedKeys() {
  formDeptExpandedKeys.value = form.departmentId != null ? getExpandKeys(deptFlat.value, form.departmentId) : []
  formSubjectExpandedKeys.value = form.subjectId != null ? getExpandKeys(subjectFlat.value, form.subjectId) : []
}

async function load() {
  const res = await getBudgetPlanPage({ pageNum: pageNum.value, pageSize: pageSize.value, ...query })
  list.value = res.list
  total.value = res.total
}

async function loadOptions() {
  deptFlat.value = await getDepartmentList()
  subjectFlat.value = await getSubjectList()
  projects.value = await getProjectList()
}

async function openEdit(row?: BudgetPlan) {
  await loadOptions()
  if (row) Object.assign(form, { id: row.id, budgetYear: row.budgetYear, budgetMonth: row.budgetMonth, departmentId: row.departmentId, subjectId: row.subjectId, projectId: row.projectId, budgetType: row.budgetType, amount: row.amount, remark: row.remark })
  else Object.assign(form, { id: undefined, budgetYear: new Date().getFullYear(), budgetMonth: undefined, departmentId: undefined, subjectId: undefined, projectId: undefined, budgetType: 'EXPENSE', amount: 0, remark: '' })
  syncFormTreeExpandedKeys()
  dialogVisible.value = true
}

async function submit() {
  try {
    await formRef.value?.validate()
    const leafIds = new Set(leafSubjectsOnly(subjectFlat.value).map((s) => s.id))
    if (form.subjectId != null && !leafIds.has(form.subjectId)) {
      ElMessage.warning('请选择末级科目')
      return
    }
    if (form.id) await updateBudgetPlan(form.id, form)
    else await createBudgetPlan(form)
    ElMessage.success('保存成功')
    dialogVisible.value = false
    load()
  } catch (e: any) {
    const msg = e?.message ?? e?.msg ?? (typeof e === 'string' ? e : '保存失败')
    ElMessage.error(msg)
  }
}

function handleDelete(row: BudgetPlan) {
  ElMessageBox.confirm('确定删除？').then(async () => { await deleteBudgetPlan(row.id!); ElMessage.success('删除成功'); load() }).catch(() => {})
}

async function onDownloadImportTemplate() {
  try {
    await downloadBudgetPlanImportTemplate()
    ElMessage.success('已开始下载模板')
  } catch {
    ElMessage.error('下载模板失败')
  }
}

async function onImportExcel(opt: UploadRequestOptions) {
  try {
    const r = await importBudgetPlans(opt.file as File)
    const summary = `导入完成：成功 ${r.success} 条，失败 ${r.fail} 条`
    if (r.errors?.length) {
      const text = r.errors.slice(0, 40).join('\n') + (r.errors.length > 40 ? '\n…' : '')
      await ElMessageBox.alert(text, summary, { type: r.fail ? 'warning' : 'success', confirmButtonText: '确定' })
    } else {
      ElMessage.success(summary)
    }
    opt.onSuccess?.({} as never)
    load()
  } catch (e: unknown) {
    opt.onError?.(e as Error)
    ElMessage.error(e instanceof Error ? e.message : '导入失败')
  }
}

onMounted(() => { loadOptions(); load() })
</script>

<style scoped>
.page :deep(.el-pagination) { margin-top: 16px; }
.query-form { margin-bottom: 16px; }
.inline-upload { display: inline-block; margin-left: 12px; vertical-align: middle; }
.inline-upload :deep(.el-upload) { display: inline-block; }
</style>
