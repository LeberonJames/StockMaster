<template>
  <div>
    <!-- 编辑器 -->
    <textarea ref="editorRef"></textarea>

    <!-- 操作按钮 -->
    <div style="margin-top: 10px">
      <el-button type="warning" @click="reset">
        重置为模板代码
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { onMounted, onBeforeUnmount, ref, watch } from 'vue'
import CodeMirror from 'codemirror'

// 引入样式
import 'codemirror/lib/codemirror.css'
import 'codemirror/theme/dracula.css'

// 引入语言模式
import 'codemirror/mode/python/python'

// props
const props = defineProps({
  value: {
    type: String,
    default: '',
  },
})

// emit
const emit = defineEmits(['update:value', 'resetCode'])

const editorRef = ref(null)
let editor = null

onMounted(() => {
  editor = CodeMirror.fromTextArea(editorRef.value, {
    value: props.value,
    mode: 'python',
    theme: 'dracula',
    lineNumbers: true,
    tabSize: 4,
    indentUnit: 4,
    lineWrapping: true,
  })

  editor.setValue(props.value || '')

  // 内容变化 → 通知父组件
  editor.on('change', () => {
    emit('update:value', editor.getValue())
  })
})

// 父组件变化 → 同步到编辑器
watch(
  () => props.value,
  (newVal) => {
    if (editor && newVal !== editor.getValue()) {
      editor.setValue(newVal || '')
    }
  }
)

onBeforeUnmount(() => {
  if (editor) {
    editor.toTextArea()
    editor = null
  }
})

// 重置
const reset = () => {
  emit('resetCode')
}
</script>

<style scoped>
:deep(.CodeMirror) {
  border: 1px solid #dcdfe6;
  height: 500px;
  font-size: 14px;
}
</style>
