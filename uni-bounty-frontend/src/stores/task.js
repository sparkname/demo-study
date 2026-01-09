import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useTaskStore = defineStore('task', () => {
  // 任务列表
  const taskList = ref([])
  const page = ref(1)
  const pageSize = ref(20)
  const total = ref(0)
  const loading = ref(false)
  const finished = ref(false)

  // 筛选条件
  const filters = ref({
    sortBy: 'createTime',  // createTime | bounty | distance
    category: 'ALL',
    campus: '',
    status: 'OPEN'
  })

  // 当前任务详情
  const currentTask = ref(null)

  // 重置列表
  function resetList() {
    taskList.value = []
    page.value = 1
    total.value = 0
    finished.value = false
  }

  // 设置筛选条件
  function setFilters(newFilters) {
    filters.value = { ...filters.value, ...newFilters }
    resetList()
  }

  // 追加任务到列表
  function appendTasks(tasks, totalCount) {
    taskList.value = [...taskList.value, ...tasks]
    total.value = totalCount
    page.value += 1

    if (taskList.value.length >= totalCount) {
      finished.value = true
    }
  }

  // 设置任务列表（替换整个列表，用于推荐和附近模式）
  function setTasks(tasks, totalCount) {
    taskList.value = tasks || []
    total.value = totalCount || tasks?.length || 0
    page.value = 1
    finished.value = true
  }

  // 更新单个任务状态
  function updateTaskStatus(taskId, status) {
    const index = taskList.value.findIndex(t => t.taskId === taskId)
    if (index > -1) {
      taskList.value[index].status = status
    }
  }

  // 移除任务
  function removeTask(taskId) {
    taskList.value = taskList.value.filter(t => t.taskId !== taskId)
  }

  return {
    taskList,
    page,
    pageSize,
    total,
    loading,
    finished,
    filters,
    currentTask,

    resetList,
    setFilters,
    appendTasks,
    setTasks,
    updateTaskStatus,
    removeTask
  }
})
