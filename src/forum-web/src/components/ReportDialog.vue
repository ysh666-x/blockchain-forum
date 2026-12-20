<script setup>
import { nextTick, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { submitReport } from '../api/forum'
import AppIcon from './AppIcon.vue'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  target: { type: Object, default: null },
})
const emit = defineEmits(['update:modelValue'])

const reasons = ['垃圾广告', '人身攻击', '违法违规', '虚假信息', '其他']
const reason = ref('垃圾广告')
const detail = ref('')
const error = ref('')
const submitting = ref(false)
const dialogRef = ref(null)

watch(
  () => props.modelValue,
  async (open) => {
    if (open) {
      reason.value = '垃圾广告'
      detail.value = ''
      error.value = ''
      submitting.value = false
    }
    await nextTick()
    const dialog = dialogRef.value
    if (!dialog) return
    if (open && !dialog.open) {
      if (typeof dialog.showModal === 'function') dialog.showModal()
      else dialog.setAttribute('open', '')
    } else if (!open && dialog.open) {
      dialog.close()
    }
  },
)

function close() {
  emit('update:modelValue', false)
}

/* Esc（cancel）或点击遮罩（closedby="any"）由浏览器关闭后，同步父组件的 v-model */
function onNativeClose() {
  if (props.modelValue) close()
}

async function submit() {
  if (submitting.value) return
  error.value = ''
  if (!props.target) {
    error.value = '缺少举报对象'
    return
  }
  submitting.value = true
  try {
    await submitReport({
      targetType: props.target.targetType,
      postId: props.target.postId,
      commentId: props.target.commentId || null,
      reason: reason.value,
      detail: detail.value.trim(),
    })
    ElMessage.success('举报已提交，管理员会尽快处理')
    close()
  } catch (e) {
    error.value = e.message || '举报提交失败'
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <dialog
    ref="dialogRef"
    class="app-dialog report-dialog"
    closedby="any"
    aria-labelledby="report-dialog-title"
    @cancel.prevent="close"
    @close="onNativeClose"
  >
    <section class="app-dialog-card">
      <header class="app-dialog-head">
        <h2 id="report-dialog-title">举报内容</h2>
        <button type="button" class="app-dialog-close" aria-label="关闭举报弹窗" @click="close">
          <AppIcon name="close" size="16" />
        </button>
      </header>

      <div class="app-dialog-body">
        <p v-if="target" class="report-target">
          举报对象：{{ target.targetType === 'POST' ? '帖子' : '评论' }}{{ target.label ? `「${target.label}」` : ` #${target.commentId || target.postId}` }}
        </p>

        <div class="form-field">
          <span class="field-label">举报原因</span>
          <div class="report-reasons" role="radiogroup" aria-label="举报原因">
            <label v-for="r in reasons" :key="r" class="report-reason" :class="{ active: reason === r }">
              <input v-model="reason" type="radio" :value="r" />
              <span>{{ r }}</span>
            </label>
          </div>
        </div>

        <div class="form-field">
          <label class="field-label" for="report-detail">补充说明（选填）</label>
          <el-input
            id="report-detail"
            v-model="detail"
            type="textarea"
            :rows="3"
            resize="none"
            maxlength="300"
            show-word-limit
            placeholder="可以补充具体情况，方便管理员核实"
          />
        </div>

        <p v-if="error" class="auth-error edit-error" role="alert">{{ error }}</p>
      </div>

      <footer class="app-dialog-foot">
        <el-button @click="close">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">提交举报</el-button>
      </footer>
    </section>
  </dialog>
</template>