<template>
  <div class="prompt-manage-container">
    <div class="search-top-container">
      <!-- 左侧：新增、批量删除、刷新按钮 -->
      <div class="left-btn-group">
        <el-button type="primary" icon="Plus" @click="handleAdd">新增</el-button>
        <el-button type="danger" icon="Delete" @click="handleBatchDel" :disabled="!selectedIds.length">批量删除</el-button>
        <el-button type="default" icon="Refresh" @click="getPromptList">刷新</el-button>
      </div>
      <!-- 右侧：查询条件区域 -->
      <el-form :model="searchForm" inline class="search-form" @submit.prevent="getPromptList">
      <el-form-item label="提示词">
        <el-input v-model="searchForm.content" placeholder="请输入提示词内容模糊搜索" clearable />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="searchForm.status" placeholder="全部" clearable>
          <el-option label="启用" value="1" />
          <el-option label="停用" value="0" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="getPromptList">查询</el-button>
        <el-button icon="RefreshLeft" @click="resetSearch">重置</el-button>
      </el-form-item>
    </el-form>
    </div>
    <!-- 表格展示区 -->
    <el-table
        v-loading="loading"
        :data="promptList"
        @selection-change="handleSelectionChange"
        class="prompt-table"
        border
        stripe
    >
      <el-table-column type="selection" width="55" />
      <el-table-column type="index" label="序号" width="60" align="center" />
      <el-table-column prop="content" label="提示词" min-width="300">
        <template #default="scope">
          <el-tooltip :content="scope.row.content" placement="top">
            <span class="text-ellipsis">{{ scope.row.content }}</span>
          </el-tooltip>
        </template>
      </el-table-column>
      <el-table-column prop="description" label="描述" min-width="200" />
      <el-table-column prop="status" label="状态" width="200" align="center">
        <template #default="scope">
          <el-switch
              v-model="scope.row.status"
              :active-value="1"
              :inactive-value="0"
              active-text="启用"
              inactive-text="停用"
              @change="handleStatusChange(scope.row)"
          />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="300" align="center">
        <template #default="scope">
          <el-button plain type="primary" size="small" icon="Edit" @click="handleEdit(scope.row)">编辑</el-button>
          <el-button plain type="danger" size="small" icon="Delete" @click="handleDel(scope.row.id)">删除</el-button>
          <el-button plain type="warning" size="small" icon="Link" @click="handleBindMenu(scope.row)">绑定菜单</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <el-pagination
        v-model:current-page="page.pageNum"
        v-model:page-size="page.pageSize"
        :total="total"
        background
        layout="prev, pager, next, jumper, ->, total"
        @size-change="getPromptList"
        @current-change="getPromptList"
    />

    <!-- 新增/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑' : '新增'" width="600px" destroy-on-close>
      <el-form :model="form" :rules="rules" ref="formRef" label-width="80px">
        <el-form-item label="提示词" prop="content">
          <el-input
              v-model="form.content"
              type="textarea"
              rows="4"
              placeholder="请输入提示词内容"
              maxlength="500"
              show-word-limit
          />
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input v-model="form.description" placeholder="请输入描述" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :label="1">启用</el-radio>
            <el-radio :label="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 提示词-菜单绑定弹窗 -->
    <el-dialog
        v-model="bindDialogVisible"
        title="提示词-菜单绑定管理"
        width="800px"
        destroy-on-close
    >
      <!-- 弹窗内：绑定核心内容 -->
      <div class="bind-content">
        <!-- 提示词信息展示（不可选，固定当前选中的提示词） -->
        <div class="prompt-info">
          <el-form :model="bindForm" inline>
            <el-form-item label="当前提示词">
              <el-input
                  v-model="bindForm.promptContent"
                  placeholder="请选择提示词"
                  disabled
                  style="width: 330px"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" icon="Refresh" @click="initBindData">刷新</el-button>
            </el-form-item>
          </el-form>
        </div>

        <!-- 双栏穿梭框 -->
        <div class="transfer-box" v-loading="bindLoading">
          <el-transfer
              v-model="bindedMenuIds"
              :data="menuAllList"
              :titles="['未绑定菜单', '已绑定菜单']"
              :filterable="true"
              filter-placeholder="请输入菜单名称搜索"
              :props="{ label: 'title', key: 'id' }"
              @change="handleTransferChange"
          />
        </div>

        <!-- 弹窗底部操作区 -->
        <div class="btn-group">
          <el-button icon="RefreshLeft" @click="handleBindReset" :disabled="!bindForm.promptId">重置</el-button>
          <el-button type="primary" icon="Save" @click="handleSaveBind" :disabled="!bindForm.promptId">保存</el-button>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {getPage, submit, update, add, remove, savePromptMenuBind, getBindedMenuIds} from "@/api/chat/prompt";
import {getMenuTree} from "@/api/system/menu";


// 状态管理
const loading = ref(false)
const promptList = ref([])
const total = ref(0)
const selectedIds = ref([])
const dialogVisible = ref(false)
const formRef = ref(null)

// 查询表单
const searchForm = reactive({
  content: null,
  status: null
})

const page = reactive({
  pageNum: 1,
  pageSize: 10,
})

// 新增/编辑表单
const form = reactive({
  id: null,
  content: null,
  description: null,
  status: 1
})

// 表单校验规则
const rules = reactive({
  content: [{ required: true, message: '请输入提示词内容', trigger: 'blur' }]
})

// ========== 绑定菜单相关状态 ==========
const bindDialogVisible = ref(false) // 绑定弹窗显示状态
const bindLoading = ref(false) // 绑定操作加载状态
const menuAllList = ref([]) // 所有系统菜单列表
const bindedMenuIds = ref([]) // 已绑定的菜单ID集合
const originBindedIds = ref([]) // 初始绑定的菜单ID（用于重置）

// 绑定表单（存储当前选中的提示词信息）
const bindForm = reactive({
  promptId: null,
  content: null
})

// 页面初始化加载列表
onMounted(() => {
  getPromptList()
  initMenuList() // 初始化菜单列表（绑定功能用）
})

// 获取提示词列表
const getPromptList = async () => {
  loading.value = true
  try {
    const res = await getPage(page.pageNum, page.pageSize, searchForm)
    if (res.data.code === 200) {
      promptList.value = res.data.data.records || res.data.data
      total.value = res.data.data.total || res.data.data.length
    }
  } catch (err) {
    ElMessage.error('获取提示词列表失败')
  } finally {
    loading.value = false
  }
}

// 重置查询条件
const resetSearch = () => {
  page.pageNum = 1
  searchForm.content = null
  searchForm.status = null
  getPromptList()
}

// 多选框选中事件
const handleSelectionChange = (val) => {
  selectedIds.value = val.map(item => item.id)
}

// 新增
const handleAdd = () => {
  Object.assign(form, { id: null, content: '', description: '', status: 1 })
  dialogVisible.value = true
}

// 编辑
const handleEdit = (row) => {
  Object.assign(form, row)
  dialogVisible.value = true
}

// 提交表单(新增/编辑)
const handleSubmit = async () => {
  await formRef.value.validate()
  try {
    let res
    if (form.id) {
      // 编辑
      res = await update(form)
    } else {
      // 新增
      res = await add(form)
    }
    if (res.data.code === 200) {
      ElMessage.success(form.id ? '修改成功' : '新增成功')
      dialogVisible.value = false
      formRef.value.resetFields()
      getPromptList()
    } else {
      ElMessage.error(res.data.msg || '操作失败')
    }
  } catch (err) {
    ElMessage.error('操作失败')
  }
}

// 单行删除
const handleDel = async (id) => {
  await ElMessageBox.confirm('确定要删除该提示词吗？删除后所有绑定关系也会同步删除！', '提示', {
    type: 'warning'
  })
  try {
    const res = await remove(id)
    if (res.data.code === 200) {
      ElMessage.success('删除成功')
      getPromptList()
    }
  } catch (err) {
    ElMessage.error('删除失败')
  }
}

// 批量删除
const handleBatchDel = async () => {
  await ElMessageBox.confirm('确定要批量删除选中的提示词吗？删除后所有绑定关系也会同步删除！', '提示', {
    type: 'warning'
  })
  try {
    const res = await remove(selectedIds.value)
    if (res.data.code === 200) {
      ElMessage.success('批量删除成功')
      getPromptList()
    }
  } catch (err) {
    ElMessage.error('批量删除失败')
  }
}

// 状态切换
const handleStatusChange = async (row) => {
  try {
    await submit({ id: row.id, status: row.status })
    ElMessage.success(row.status === 1 ? '启用成功' : '停用成功')
  } catch (err) {
    ElMessage.error('状态修改失败')
  } finally {
    getPromptList()
  }
}

/**
 * 初始化所有系统菜单列表（页面加载时执行，只加载一次）
 */
const initMenuList = async () => {
  try {
    const menuRes = await getMenuTree() // 获取系统菜单树
    if (menuRes.data.code === 200) {
      menuAllList.value = flatMenuTree(menuRes.data.data) // 扁平化菜单树
    }
  } catch (err) {
    ElMessage.error('初始化菜单列表失败')
  }
}

/**
 * 点击「绑定菜单」按钮，打开弹窗并加载当前提示词的绑定关系
 */
const handleBindMenu = (row) => {
  // 初始化绑定表单
  bindForm.promptId = row.id
  bindForm.promptContent = row.content
  // 打开弹窗
  bindDialogVisible.value = true
  // 加载该提示词已绑定的菜单
  loadBindedMenuIds(row.id)
}

/**
 * 加载指定提示词已绑定的菜单ID
 */
const loadBindedMenuIds = async (promptId) => {
  bindLoading.value = true
  try {
    const res = await getBindedMenuIds(promptId)
    if (res.data.code === 200) {
      bindedMenuIds.value = res.data.data || []
      originBindedIds.value = [...bindedMenuIds.value]
    }
  } catch (err) {
    ElMessage.error('获取绑定关系失败')
    bindedMenuIds.value = []
    originBindedIds.value = []
  } finally {
    bindLoading.value = false
  }
}

/**
 * 初始化绑定数据（弹窗内刷新按钮）
 */
const initBindData = () => {
  if (!bindForm.promptId) {
    ElMessage.warning('请先选择提示词')
    return
  }
  loadBindedMenuIds(bindForm.promptId)
  ElMessage.success('已刷新绑定数据')
}

/**
 * 穿梭框数据变化事件
 */
const handleTransferChange = (value) => {
  bindedMenuIds.value = value
}

/**
 * 重置绑定选择（恢复到初始状态）
 */
const handleBindReset = () => {
  bindedMenuIds.value = [...originBindedIds.value]
  ElMessage.success('已重置为初始绑定状态')
}

/**
 * 保存绑定关系
 */
const handleSaveBind = async () => {
  if (!bindForm.promptId) return

  // 计算新增绑定和要解绑的菜单ID
  const addMenuIds = bindedMenuIds.value.filter(id => !originBindedIds.value.includes(id));
  const delMenuIds = originBindedIds.value.filter(id => !bindedMenuIds.value.includes(id));

  if (addMenuIds.length === 0 && delMenuIds.length === 0) {
    ElMessage.info('暂无变更，无需保存')
    return
  }

  bindLoading.value = true
  try {
    // 调用后端保存接口
    const res = await savePromptMenuBind(bindForm.promptId, addMenuIds, delMenuIds)
    if (res.data.code === 200) {
      ElMessage.success('保存成功！')
      originBindedIds.value = [...bindedMenuIds.value]
    } else {
      ElMessage.error(res.data.msg || '保存失败')
    }
  } catch (err) {
    ElMessage.error('保存失败')
  } finally {
    bindLoading.value = false
  }
}

/**
 * 工具方法：扁平化BladeX树形菜单，生成带层级名称的一维数组
 */
const flatMenuTree = (tree, parentName = '', level = 0) => {
  let result = []
  tree.forEach(item => {
    const title = parentName ? `${parentName} > ${item.title}` : item.title
    result.push({
      id: item.id,
      title: title,
      parentId: item.parentId
    })
    if (item.children && item.children.length > 0) {
      result = result.concat(flatMenuTree(item.children, title, level + 1))
    }
  })
  return result
}
</script>

<style scoped>
.prompt-manage-container {
  height: 100%;
  padding: 20px;
}
.search-top-container {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}
/* 左侧按钮间距 */
.left-btn-group :deep(.el-button) {
  margin-right: 8px;
}
.text-ellipsis {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  display: block;
}
.search-form .el-input {
  width: 200px;
}
.search-form .el-select {
  width: 100px;
}
.prompt-table {
  height: calc(100% - 100px);
  margin-bottom: 20px;
}
.prompt-info {
  margin-bottom: 20px;
}
.transfer-box {
  margin-bottom: 20px;
}
.btn-group {
  text-align: right;
  margin-top: 10px;
}
.btn-group :deep(.el-button) {
  margin-left: 8px;
}
:deep(.el-transfer-panel) {
  width: 280px;
}
:deep(.el-dialog__body) {
  padding: 20px;
}
</style>