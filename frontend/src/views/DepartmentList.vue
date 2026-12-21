<template>
  <div class="page">
    <el-card>
      <el-form :inline="true" class="query-form">
        <el-form-item label="编码"><el-input v-model="query.code" placeholder="编码" clearable /></el-form-item>
        <el-form-item label="名称"><el-input v-model="query.name" placeholder="名称" clearable /></el-form-item>
        <el-form-item>
          <el-button type="primary" @click="applyFilter">查询</el-button>
          <el-button @click="openEdit()">新增</el-button>
        </el-form-item>
      </el-form>
      <el-table :data="treeData" row-key="id" border stripe default-expand-all :tree-props="{ children: 'children' }">
        <el-table-column prop="name" label="名称" min-width="220" />
        <el-table-column prop="code" label="编码" width="140" />
        <el-table-column prop="sortOrder" label="排序" width="80" />
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
    <el-dialog v-model="dialogVisible" title="部门" width="520px" @close="formRef?.resetFields()">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="88">
        <el-form-item label="上级部门">
          <el-tree-select
            v-model="form.parentId"
            :data="parentTreeOptions"
            :props="{ label: 'name', value: 'id', children: 'children' }"
            check-strictly
            clearable
            placeholder="无（顶级部门）"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="编码" prop="code"><el-input v-model="form.code" /></el-form-item>
        <el-form-item label="名称" prop="name"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="排序" prop="sortOrder"><el-input-number v-model="form.sortOrder" :min="0" /></el-form-item>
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
import { getDepartmentList, createDepartment, updateDepartment, deleteDepartment, type Department } from '@/api/department'
import { listToTree, filterFlatWithAncestors, excludeSubtreeIds, type TreeNode } from '@/utils/tree'

const flatList = ref<Department[]>([])
const query = reactive({ code: '', name: '' })
const filteredFlat = ref<Department[]>([])

const treeData = computed(() => listToTree(filteredFlat.value))

const parentTreeOptions = computed((): TreeNode<Department>[] => {
  const src = excludeSubtreeIds(flatList.value, form.id)
  return listToTree(src)
})

const dialogVisible = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<Department & { parentId?: number }>({
  code: '',
  name: '',
  sortOrder: 0,
  parentId: undefined,
})
const rules: FormRules = { code: [{ required: true, message: '请输入编码' }], name: [{ required: true, message: '请输入名称' }] }

async function load() {
  flatList.value = await getDepartmentList()
  applyFilter()
}

function applyFilter() {
  const code = query.code.trim()
  const name = query.name.trim()
  if (!code && !name) {
    filteredFlat.value = flatList.value
    return
  }
  filteredFlat.value = filterFlatWithAncestors(flatList.value, (row) => {
    const okCode = !code || (row.code && row.code.includes(code))
    const okName = !name || (row.name && row.name.includes(name))
    return !!(okCode && okName)
  })
}

function openEdit(row?: Department) {
  if (row) {
    Object.assign(form, {
      id: row.id,
      code: row.code,
      name: row.name,
      sortOrder: row.sortOrder ?? 0,
      parentId: row.parentId && row.parentId !== 0 ? row.parentId : undefined,
    })
  } else {
    Object.assign(form, { id: undefined, code: '', name: '', sortOrder: 0, parentId: undefined })
  }
  dialogVisible.value = true
}

async function submit() {
  await formRef.value?.validate()
  const payload: Department = {
    code: form.code,
    name: form.name,
    sortOrder: form.sortOrder ?? 0,
    parentId: form.parentId ?? 0,
  }
  if (form.id) await updateDepartment(form.id, { ...payload, id: form.id })
  else await createDepartment(payload)
  ElMessage.success('保存成功')
  dialogVisible.value = false
  load()
}

function handleDelete(row: Department) {
  ElMessageBox.confirm('确定删除？', '提示').then(async () => {
    await deleteDepartment(row.id!)
    ElMessage.success('删除成功')
    load()
  }).catch(() => {})
}

onMounted(load)
</script>

<style scoped>
.query-form { margin-bottom: 16px; }
</style>
