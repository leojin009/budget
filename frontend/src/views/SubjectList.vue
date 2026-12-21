<template>
  <div class="page">
    <el-card>
      <el-form :inline="true" class="query-form">
        <el-form-item label="编码"><el-input v-model="query.code" placeholder="编码" clearable /></el-form-item>
        <el-form-item label="名称"><el-input v-model="query.name" placeholder="名称" clearable /></el-form-item>
        <el-form-item label="类型">
          <el-select v-model="query.type" placeholder="类型" clearable style="width: 100px">
            <el-option label="收入" value="INCOME" />
            <el-option label="成本" value="COST" />
            <el-option label="费用" value="EXPENSE" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="applyFilter">查询</el-button>
          <el-button @click="openEdit()">新增</el-button>
        </el-form-item>
      </el-form>
      <el-table :data="treeData" row-key="id" border stripe default-expand-all :tree-props="{ children: 'children' }">
        <el-table-column prop="name" label="名称" min-width="200" />
        <el-table-column prop="code" label="编码" width="120" />
        <el-table-column prop="type" label="类型" width="100">
          <template #default="{ row }">{{ typeMap[row.type] || row.type }}</template>
        </el-table-column>
        <el-table-column prop="enabled" label="启用" width="80">
          <template #default="{ row }">{{ row.enabled ? '是' : '否' }}</template>
        </el-table-column>
        <el-table-column prop="sortOrder" label="排序" width="80" />
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
    <el-dialog v-model="dialogVisible" title="科目" width="520px" @close="formRef?.resetFields()">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="88">
        <el-form-item label="类型" prop="type">
          <el-select v-model="form.type" placeholder="类型" style="width: 100%" @change="onTypeChange">
            <el-option label="收入" value="INCOME" />
            <el-option label="成本" value="COST" />
            <el-option label="费用" value="EXPENSE" />
          </el-select>
        </el-form-item>
        <el-form-item label="上级科目">
          <el-tree-select
            v-model="form.parentId"
            :data="parentTreeOptions"
            :props="{ label: 'name', value: 'id', children: 'children' }"
            check-strictly
            clearable
            placeholder="无（顶级科目）"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="编码" prop="code"><el-input v-model="form.code" /></el-form-item>
        <el-form-item label="名称" prop="name"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="启用"><el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.sortOrder" :min="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { getSubjectList, createSubject, updateSubject, deleteSubject, type Subject } from '@/api/subject'
import { listToTree, filterFlatWithAncestors, excludeSubtreeIds, type TreeNode } from '@/utils/tree'

const typeMap: Record<string, string> = { INCOME: '收入', COST: '成本', EXPENSE: '费用' }
const flatList = ref<Subject[]>([])
const query = reactive({ code: '', name: '', type: '' })
const filteredFlat = ref<Subject[]>([])

const treeData = computed(() => listToTree(filteredFlat.value))

const parentTreeOptions = computed((): TreeNode<Subject>[] => {
  const sameType = flatList.value.filter((s) => s.type === form.type)
  const src = excludeSubtreeIds(sameType, form.id)
  return listToTree(src)
})

const dialogVisible = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<Subject & { parentId?: number }>({
  code: '',
  name: '',
  type: 'EXPENSE',
  enabled: 1,
  sortOrder: 0,
  parentId: undefined,
})
const rules: FormRules = { code: [{ required: true }], name: [{ required: true }], type: [{ required: true }] }

async function load() {
  flatList.value = await getSubjectList()
  applyFilter()
}

function applyFilter() {
  const code = query.code.trim()
  const name = query.name.trim()
  const type = query.type
  if (!code && !name && !type) {
    filteredFlat.value = flatList.value
    return
  }
  filteredFlat.value = filterFlatWithAncestors(flatList.value, (row) => {
    const okCode = !code || row.code.includes(code)
    const okName = !name || row.name.includes(name)
    const okType = !type || row.type === type
    return okCode && okName && okType
  })
}

function onTypeChange() {
  form.parentId = undefined
}

function openEdit(row?: Subject) {
  if (row) {
    Object.assign(form, {
      id: row.id,
      code: row.code,
      name: row.name,
      type: row.type,
      enabled: row.enabled ?? 1,
      sortOrder: row.sortOrder ?? 0,
      parentId: row.parentId && row.parentId !== 0 ? row.parentId : undefined,
    })
  } else {
    Object.assign(form, {
      id: undefined,
      code: '',
      name: '',
      type: 'EXPENSE',
      enabled: 1,
      sortOrder: 0,
      parentId: undefined,
    })
  }
  dialogVisible.value = true
}

async function submit() {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }
  try {
    const payload: Subject = {
      code: form.code,
      name: form.name,
      type: form.type,
      enabled: form.enabled ?? 1,
      sortOrder: form.sortOrder ?? 0,
      parentId: form.parentId ?? 0,
    }
    if (form.id) await updateSubject(form.id, { ...payload, id: form.id })
    else await createSubject(payload)
    ElMessage.success('保存成功')
    dialogVisible.value = false
    load()
  } catch (e: unknown) {
    const msg = e instanceof Error ? e.message : typeof e === 'string' ? e : ''
    ElMessage.error(msg || '保存失败')
  }
}

function handleDelete(row: Subject) {
  ElMessageBox.confirm('确定删除？').then(async () => {
    await deleteSubject(row.id!)
    ElMessage.success('删除成功')
    load()
  }).catch(() => {})
}

onMounted(load)
</script>

<style scoped>
.query-form { margin-bottom: 16px; }
</style>
