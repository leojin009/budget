<template>
  <div class="page">
    <el-card>
      <el-form :inline="true" class="query-form">
        <el-form-item label="编码"><el-input v-model="query.code" placeholder="编码" clearable /></el-form-item>
        <el-form-item label="名称"><el-input v-model="query.name" placeholder="名称" clearable /></el-form-item>
        <el-form-item>
          <el-button type="primary" @click="load">查询</el-button>
          <el-button @click="openEdit()">新增</el-button>
        </el-form-item>
      </el-form>
      <el-table :data="list" border stripe>
        <el-table-column prop="code" label="编码" width="120" />
        <el-table-column prop="name" label="名称" />
        <el-table-column prop="enabled" label="启用" width="80">
          <template #default="{ row }">{{ row.enabled ? '是' : '否' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination v-model:current-page="pageNum" v-model:page-size="pageSize" :total="total" layout="total, sizes, prev, pager, next" @current-change="load" @size-change="load" />
    </el-card>
    <el-dialog v-model="dialogVisible" title="项目" width="500px" @close="formRef?.resetFields()">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80">
        <el-form-item label="编码" prop="code"><el-input v-model="form.code" /></el-form-item>
        <el-form-item label="名称" prop="name"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="启用"><el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { getProjectPage, createProject, updateProject, deleteProject, type Project } from '@/api/project'

const list = ref<Project[]>([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const query = reactive({ code: '', name: '' })
const dialogVisible = ref(false)
const formRef = ref<FormInstance>()
const form = reactive<Project>({ code: '', name: '', enabled: 1 })
const rules: FormRules = { code: [{ required: true }], name: [{ required: true }] }

async function load() {
  const res = await getProjectPage({ pageNum: pageNum.value, pageSize: pageSize.value, ...query })
  list.value = res.list
  total.value = res.total
}

function openEdit(row?: Project) {
  if (row) Object.assign(form, { id: row.id, code: row.code, name: row.name, enabled: row.enabled ?? 1 })
  else Object.assign(form, { id: undefined, code: '', name: '', enabled: 1 })
  dialogVisible.value = true
}

async function submit() {
  await formRef.value?.validate()
  if (form.id) await updateProject(form.id, form)
  else await createProject(form)
  ElMessage.success('保存成功')
  dialogVisible.value = false
  load()
}

function handleDelete(row: Project) {
  ElMessageBox.confirm('确定删除？').then(async () => {
    await deleteProject(row.id!)
    ElMessage.success('删除成功')
    load()
  }).catch(() => {})
}

onMounted(load)
</script>

<style scoped>
.page :deep(.el-pagination) { margin-top: 16px; }
.query-form { margin-bottom: 16px; }
</style>
