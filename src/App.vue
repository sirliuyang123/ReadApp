<template>
  <el-config-provider>
    <main class="app-shell">
      <aside class="sidebar">
        <div class="brand">
          <div class="brand-mark">R</div>
          <div>
            <h1>ReadPaw</h1>
            <p>文档转换阅读器</p>
          </div>
        </div>

        <el-menu class="nav-menu" :default-active="activeSection" @select="focusSection">
          <el-menu-item index="convert">
            <el-icon><Document /></el-icon>
            <span>格式转换</span>
          </el-menu-item>
          <el-menu-item index="preview">
            <el-icon><View /></el-icon>
            <span>阅读预览</span>
          </el-menu-item>
          <el-menu-item index="library">
            <el-icon><Collection /></el-icon>
            <span>生成记录</span>
          </el-menu-item>
          <el-sub-menu index="translation">
            <template #title>
              <el-icon><Setting /></el-icon>
              <span>英译中设置</span>
            </template>
            <el-menu-item index="model">模型配置</el-menu-item>
            <el-menu-item index="ocr">OCR 配置</el-menu-item>
            <el-menu-item index="glossary">翻译术语库</el-menu-item>
            <el-menu-item index="memory">翻译记忆</el-menu-item>
          </el-sub-menu>
        </el-menu>

        <div class="sidebar-panel">
          <template v-if="isTranslationWorkspace">
            <span>英译中配置完整度</span>
            <strong>{{ configScore }}%</strong>
            <el-progress :percentage="configScore" :show-text="false" />
            <small>{{ selectedModel.label }} · {{ outputModeLabel }}</small>
          </template>
          <template v-else>
            <span>今日转换</span>
            <strong>{{ todayCount }}</strong>
            <el-progress :percentage="storageUsed" :show-text="false" />
            <small>可用工作空间 {{ freeSpace }} GB</small>
          </template>
        </div>
      </aside>

      <section class="workspace">
        <header class="topbar">
          <div>
            <p class="eyebrow">{{ isTranslationWorkspace ? 'English to Chinese Translation' : 'iOS 阅读格式生成工具' }}</p>
            <h2>{{ isTranslationWorkspace ? '英译中参数设置' : '把 Word / TXT / PDF 转成适合 iPhone 和 iPad 阅读的文档' }}</h2>
          </div>
          <div class="top-actions">
            <template v-if="isTranslationWorkspace">
              <el-button :icon="CopyDocument" @click="exportConfig">导出配置</el-button>
              <el-button type="primary" :icon="Check" @click="saveConfig">保存设置</el-button>
            </template>
            <template v-else>
              <el-button :icon="Setting" @click="showSettings = true">偏好设置</el-button>
              <el-button type="primary" :icon="Download" @click="exportAll">导出清单</el-button>
            </template>
          </div>
        </header>

        <template v-if="!isTranslationWorkspace">
          <section class="tool-grid converter-grid">
            <section
              ref="convertPanel"
              class="panel upload-panel"
              :class="{ 'is-menu-target': highlightedPanel === 'upload' }"
            >
              <div class="panel-title">
                <div class="panel-heading">
                  <span>01</span>
                  <h3>导入文件</h3>
                </div>
                <el-tag type="success" effect="light">支持 .doc .docx .txt .pdf</el-tag>
              </div>

              <el-upload
                drag
                multiple
                action="#"
                :auto-upload="false"
                :show-file-list="false"
                :on-change="handleConvertFileChange"
                accept=".doc,.docx,.txt,.pdf"
                class="dropzone"
              >
                <el-icon class="upload-icon"><UploadFilled /></el-icon>
                <div class="upload-copy">
                  <strong>拖入文档，或点击选择文件</strong>
                  <small>会尽量识别章节、标题、段落和图片占位</small>
                </div>
              </el-upload>

              <div class="file-actions">
                <span>{{ files.length }} 个文件待处理</span>
                <el-button text :icon="Delete" @click="clearFiles">清空列表</el-button>
              </div>

              <div class="file-list">
                <div
                  v-for="file in files"
                  :key="file.id"
                  class="file-row"
                  :class="{ 'is-active': file.id === activeFileId }"
                  @click="selectFile(file.id)"
                >
                  <el-icon><Document /></el-icon>
                  <div>
                    <strong>{{ file.name }}</strong>
                    <span>{{ file.meta }}</span>
                  </div>
                  <el-tag :type="file.type">{{ file.status }}</el-tag>
                  <el-button text :icon="Delete" aria-label="移除文件" @click.stop="removeFile(file.id)" />
                </div>
              </div>
            </section>

            <section
              ref="settingsPanel"
              class="panel settings-panel"
              :class="{ 'is-menu-target': highlightedPanel === 'settings' }"
            >
              <div class="panel-title">
                <div class="panel-heading">
                  <span>02</span>
                  <h3>转换设置</h3>
                </div>
              </div>

              <el-form label-position="top">
                <el-form-item label="目标格式">
                  <el-segmented v-model="format" :options="formats" block />
                </el-form-item>
                <el-form-item label="阅读主题">
                  <el-radio-group v-model="theme">
                    <el-radio-button label="清澈蓝" />
                    <el-radio-button label="纸张白" />
                    <el-radio-button label="夜读" />
                  </el-radio-group>
                </el-form-item>
                <el-form-item label="字体与字号">
                  <div class="typography-controls">
                    <el-select v-model="fontFamily" filterable>
                      <el-option
                        v-for="font in fontOptions"
                        :key="font.value"
                        :label="font.label"
                        :value="font.value"
                      />
                    </el-select>
                    <div class="slider-field">
                      <span>{{ fontSize }}px</span>
                      <el-slider v-model="fontSize" :min="10" :max="24" />
                    </div>
                  </div>
                </el-form-item>
                <el-form-item label="设备适配">
                  <div class="device-controls">
                    <el-segmented v-model="deviceType" :options="deviceTypes" block @change="handleDeviceTypeChange" />
                    <el-select v-model="deviceModel" filterable>
                      <el-option
                        v-for="item in deviceModelOptions"
                        :key="item.value"
                        :label="item.label"
                        :value="item.value"
                      />
                    </el-select>
                    <small>预览视口：{{ selectedDevice.width }} × {{ selectedDevice.height }}</small>
                  </div>
                </el-form-item>
                <el-form-item label="版式优化">
                  <div class="toggle-list compact-toggle-list">
                    <button class="toggle-card" :class="{ 'is-active': toc }" type="button" @click="toc = !toc">
                      <strong>生成目录</strong>
                      <small>按页面标题写入导航</small>
                    </button>
                    <button class="toggle-card" :class="{ 'is-active': keepImages }" type="button" @click="keepImages = !keepImages">
                      <strong>保留图片</strong>
                      <small>保留图片占位和说明</small>
                    </button>
                    <button class="toggle-card" :class="{ 'is-active': smartBreaks }" type="button" @click="smartBreaks = !smartBreaks">
                      <strong>智能分页</strong>
                      <small>按段落节奏优化分页</small>
                    </button>
                  </div>
                </el-form-item>
              </el-form>
            </section>

            <section
              ref="previewPanel"
              class="panel preview-panel"
              :class="{ 'is-menu-target': highlightedPanel === 'preview' }"
            >
              <div class="panel-title">
                <div class="panel-heading">
                  <span>03</span>
                  <h3>所见即所得预览</h3>
                </div>
                <span class="device-summary">{{ selectedDevice.label }}</span>
              </div>

              <div class="reader-frame" :class="[deviceClass, themeClass]" :style="readerFrameStyle">
                <div class="reader-toolbar">
                  <span></span>
                  <strong>阅读预览</strong>
                  <span></span>
                </div>
                <article class="reader-page" :style="readerStyle">
                  <p class="chapter">{{ currentPageData.chapter }}</p>
                  <h4>{{ currentPageData.title }}</h4>
                  <p v-for="paragraph in currentPageData.paragraphs" :key="paragraph">{{ paragraph }}</p>
                </article>
              </div>
            </section>

            <section
              ref="libraryPanel"
              class="panel output-panel"
              :class="{ 'is-menu-target': highlightedPanel === 'library' }"
            >
              <div class="panel-title output-title">
                <div class="panel-heading">
                  <span>04</span>
                  <h3>生成状态</h3>
                </div>
                <el-button type="primary" :icon="RefreshRight" :loading="converting" @click="simulateConvert">
                  {{ converting ? '转换中' : '开始转换' }}
                </el-button>
              </div>

              <div class="conversion-meter">
                <el-progress type="dashboard" :percentage="progress" :color="progressColors" />
                <div>
                  <strong>{{ progressText }}</strong>
                  <span>当前输出：{{ format }}</span>
                </div>
              </div>

              <el-empty v-if="results.length === 0" description="暂无生成文件" :image-size="72" />
              <div v-else class="result-list">
                <div v-for="item in results" :key="item.id" class="result-row">
                  <el-icon><Document /></el-icon>
                  <div>
                    <strong>{{ item.name }}</strong>
                    <span>{{ item.size }}</span>
                  </div>
                  <el-button text :icon="Download" @click="downloadResult(item)">下载</el-button>
                </div>
              </div>
            </section>
          </section>
        </template>

        <template v-else>
          <section class="summary-strip">
            <div v-for="item in summaryCards" :key="item.label" class="summary-item">
              <span>{{ item.label }}</span>
              <strong>{{ item.value }}</strong>
            </div>
          </section>

          <section class="tool-grid">
            <section
              ref="modelPanel"
              class="panel model-panel"
              :class="{ 'is-menu-target': highlightedPanel === 'model' }"
            >
              <div class="panel-title">
                <div class="panel-heading">
                  <span>01</span>
                  <h3>模型选择与生成参数</h3>
                </div>
                <el-tag type="success" effect="light">对应后端 providerConfig</el-tag>
              </div>

              <el-form label-position="top">
                <div class="form-grid">
                  <el-form-item label="模型供应商">
                    <el-select v-model="modelConfig.provider" filterable @change="handleProviderChange">
                      <el-option v-for="provider in providerOptions" :key="provider.value" :label="provider.label" :value="provider.value" />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="模型">
                    <el-select v-model="modelConfig.model" filterable>
                      <el-option v-for="model in modelOptions" :key="model.value" :label="model.label" :value="model.value">
                        <div class="option-row">
                          <span>{{ model.label }}</span>
                          <small>{{ model.context }}</small>
                        </div>
                      </el-option>
                    </el-select>
                  </el-form-item>
                </div>

                <div class="form-grid">
                  <el-form-item label="Base URL">
                    <el-input v-model="modelConfig.baseUrl" placeholder="https://api.example.com/v1" />
                  </el-form-item>
                  <el-form-item label="API Key">
                    <el-input v-model="modelConfig.apiKey" type="password" show-password placeholder="仅保存在本机浏览器" />
                  </el-form-item>
                </div>

                <div class="slider-grid">
                  <el-form-item label="温度">
                    <div class="slider-field">
                      <span>{{ modelConfig.temperature.toFixed(1) }}</span>
                      <el-slider v-model="modelConfig.temperature" :min="0" :max="1" :step="0.1" />
                    </div>
                  </el-form-item>
                  <el-form-item label="上下文长度">
                    <el-input-number v-model="modelConfig.maxContextTokens" :min="2000" :max="200000" :step="1000" />
                  </el-form-item>
                  <el-form-item label="并发数">
                    <el-input-number v-model="modelConfig.concurrency" :min="1" :max="8" />
                  </el-form-item>
                  <el-form-item label="失败重试">
                    <el-input-number v-model="modelConfig.retryCount" :min="0" :max="5" />
                  </el-form-item>
                </div>

                <el-form-item label="翻译风格">
                  <el-segmented v-model="translationOptions.style" :options="styleOptions" block />
                </el-form-item>
                <el-form-item label="输出模式">
                  <el-radio-group v-model="translationOptions.outputMode">
                    <el-radio-button label="CHINESE_ONLY">仅中文</el-radio-button>
                    <el-radio-button label="BILINGUAL">双语对照</el-radio-button>
                    <el-radio-button label="ANNOTATED_ORIGINAL">原文注释</el-radio-button>
                  </el-radio-group>
                </el-form-item>
              </el-form>
            </section>

            <section
              ref="ocrPanel"
              class="panel ocr-panel"
              :class="{ 'is-menu-target': highlightedPanel === 'ocr' }"
            >
              <div class="panel-title">
                <div class="panel-heading">
                  <span>02</span>
                  <h3>OCR 与版面识别</h3>
                </div>
                <el-switch v-model="ocrConfig.enabled" active-text="启用 OCR" />
              </div>

              <el-form label-position="top">
                <div class="form-grid">
                  <el-form-item label="OCR 引擎">
                    <el-select v-model="ocrConfig.engine" :disabled="!ocrConfig.enabled">
                      <el-option label="PaddleOCR 本地" value="paddleocr" />
                      <el-option label="Tesseract 本地" value="tesseract" />
                      <el-option label="云端视觉模型" value="vision-model" />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="识别语言">
                    <el-select v-model="ocrConfig.languages" multiple collapse-tags :disabled="!ocrConfig.enabled">
                      <el-option label="英文" value="eng" />
                      <el-option label="简体中文" value="chi_sim" />
                      <el-option label="繁体中文" value="chi_tra" />
                    </el-select>
                  </el-form-item>
                </div>

                <div class="toggle-list">
                  <button
                    v-for="item in ocrToggles"
                    :key="item.key"
                    class="toggle-card"
                    :class="{ 'is-active': ocrConfig[item.key], 'is-disabled': !ocrConfig.enabled }"
                    type="button"
                    :disabled="!ocrConfig.enabled"
                    @click="ocrConfig[item.key] = !ocrConfig[item.key]"
                  >
                    <strong>{{ item.title }}</strong>
                    <small>{{ item.description }}</small>
                  </button>
                </div>

                <el-form-item label="低置信度阈值">
                  <div class="slider-field">
                    <span>{{ ocrConfig.lowConfidenceThreshold }}%</span>
                    <el-slider v-model="ocrConfig.lowConfidenceThreshold" :min="50" :max="95" :disabled="!ocrConfig.enabled" />
                  </div>
                </el-form-item>
              </el-form>
            </section>

            <section
              ref="glossaryPanel"
              class="panel glossary-panel"
              :class="{ 'is-menu-target': highlightedPanel === 'glossary' }"
            >
              <div class="panel-title">
                <div class="panel-heading">
                  <span>03</span>
                  <h3>翻译术语库</h3>
                </div>
                <el-button :icon="Plus" @click="addGlossaryTerm">新增术语</el-button>
              </div>

              <div class="table-wrap">
                <el-table :data="glossaryTerms" height="330">
                  <el-table-column prop="source" label="英文术语" min-width="150">
                    <template #default="{ row }">
                      <el-input v-model="row.source" placeholder="Original term" />
                    </template>
                  </el-table-column>
                  <el-table-column prop="target" label="中文译法" min-width="150">
                    <template #default="{ row }">
                      <el-input v-model="row.target" placeholder="固定译法" />
                    </template>
                  </el-table-column>
                  <el-table-column prop="note" label="说明" min-width="170">
                    <template #default="{ row }">
                      <el-input v-model="row.note" placeholder="语境、禁译、大小写要求" />
                    </template>
                  </el-table-column>
                  <el-table-column label="保护" width="86" align="center">
                    <template #default="{ row }">
                      <el-switch v-model="row.protected" />
                    </template>
                  </el-table-column>
                  <el-table-column width="54" align="center">
                    <template #default="{ $index }">
                      <el-button text :icon="Delete" aria-label="删除术语" @click="removeGlossaryTerm($index)" />
                    </template>
                  </el-table-column>
                </el-table>
              </div>
            </section>

            <section
              ref="memoryPanel"
              class="panel memory-panel"
              :class="{ 'is-menu-target': highlightedPanel === 'memory' }"
            >
              <div class="panel-title">
                <div class="panel-heading">
                  <span>04</span>
                  <h3>翻译记忆与高级能力</h3>
                </div>
                <el-switch v-model="memoryConfig.enabled" active-text="启用 TM" />
              </div>

              <div class="memory-grid">
                <div class="memory-control">
                  <label>相似片段复用阈值</label>
                  <div class="slider-field">
                    <span>{{ memoryConfig.matchThreshold }}%</span>
                    <el-slider v-model="memoryConfig.matchThreshold" :min="60" :max="100" :disabled="!memoryConfig.enabled" />
                  </div>
                </div>
                <div class="memory-control">
                  <label>检索窗口</label>
                  <el-input-number v-model="memoryConfig.retrievalWindow" :min="1" :max="20" :disabled="!memoryConfig.enabled" />
                </div>
              </div>

              <div class="toggle-list">
                <button
                  v-for="item in memoryToggles"
                  :key="item.key"
                  class="toggle-card"
                  :class="{ 'is-active': memoryConfig[item.key], 'is-disabled': !memoryConfig.enabled }"
                  type="button"
                  :disabled="!memoryConfig.enabled"
                  @click="memoryConfig[item.key] = !memoryConfig[item.key]"
                >
                  <strong>{{ item.title }}</strong>
                  <small>{{ item.description }}</small>
                </button>
              </div>
            </section>
          </section>

          <section class="bottom-grid">
            <section class="panel upload-panel">
              <div class="panel-title">
                <div class="panel-heading">
                  <span>05</span>
                  <h3>英译中任务测试</h3>
                </div>
                <el-tag effect="light">支持 .txt .doc .docx .pdf</el-tag>
              </div>

              <el-upload
                drag
                action="#"
                :auto-upload="false"
                :show-file-list="false"
                :on-change="handleTranslationFileChange"
                accept=".txt,.doc,.docx,.pdf"
                class="dropzone"
              >
                <el-icon class="upload-icon"><UploadFilled /></el-icon>
                <div class="upload-copy">
                  <strong>{{ translationFile ? translationFile.name : '拖入英文原文，或点击选择文件' }}</strong>
                  <small>{{ translationFile ? translationFileMeta : '创建任务时会携带模型、术语库和记忆参数' }}</small>
                </div>
              </el-upload>

              <div class="task-actions">
                <el-button :icon="RefreshRight" @click="testConfiguration">测试参数</el-button>
                <el-button type="primary" :icon="UploadFilled" :loading="creatingJob" @click="createTranslationJob">
                  创建英译中任务
                </el-button>
              </div>
            </section>

            <section class="panel preview-panel">
              <div class="panel-title">
                <div class="panel-heading">
                  <span>06</span>
                  <h3>请求预览与建议</h3>
                </div>
                <el-button text :icon="CopyDocument" @click="copyPayload">复制 JSON</el-button>
              </div>

              <pre class="payload-preview">{{ payloadPreview }}</pre>

              <div class="suggestion-list">
                <div v-for="suggestion in productSuggestions" :key="suggestion.title" class="suggestion-item">
                  <strong>{{ suggestion.title }}</strong>
                  <span>{{ suggestion.description }}</span>
                </div>
              </div>
            </section>
          </section>
        </template>

        <el-dialog v-model="showSettings" title="偏好设置" width="420px">
          <el-form label-position="top">
            <el-form-item label="默认输出格式">
              <el-segmented v-model="format" :options="formats" block />
            </el-form-item>
            <el-form-item label="默认设备">
              <el-segmented v-model="deviceType" :options="deviceTypes" block @change="handleDeviceTypeChange" />
              <el-select v-model="deviceModel" class="dialog-device-select" filterable>
                <el-option v-for="item in deviceModelOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="转换后操作">
              <div class="switch-list">
                <el-switch v-model="autoDownload" active-text="完成后自动下载" />
                <el-switch v-model="notifyDone" active-text="显示完成提醒" />
              </div>
            </el-form-item>
          </el-form>
          <template #footer>
            <el-button @click="showSettings = false">取消</el-button>
            <el-button type="primary" @click="saveConverterSettings">保存</el-button>
          </template>
        </el-dialog>
      </section>
    </main>
  </el-config-provider>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { ElMessage, ElNotification } from 'element-plus'
import {
  Check,
  Collection,
  CopyDocument,
  Delete,
  Document,
  Download,
  Plus,
  RefreshRight,
  Setting,
  UploadFilled,
  View
} from '@element-plus/icons-vue'

const TRANSLATION_STORAGE_KEY = 'readpaw-translation-config-v1'
const translationSections = new Set(['model', 'ocr', 'glossary', 'memory'])

const activeSection = ref('convert')
const highlightedPanel = ref('')
const showSettings = ref(false)

const convertPanel = ref()
const settingsPanel = ref()
const previewPanel = ref()
const libraryPanel = ref()
const modelPanel = ref()
const ocrPanel = ref()
const glossaryPanel = ref()
const memoryPanel = ref()

const format = ref('EPUB')
const theme = ref('清澈蓝')
const fontSize = ref(18)
const defaultFontFamily = '"Microsoft YaHei", sans-serif'
const fontFamily = ref(defaultFontFamily)
const toc = ref(true)
const keepImages = ref(true)
const smartBreaks = ref(true)
const deviceType = ref('iPhone')
const deviceModel = ref('iphone-16-pro')
const progress = ref(0)
const converting = ref(false)
const autoDownload = ref(false)
const notifyDone = ref(true)
const activeFileId = ref('')
const currentPage = ref(0)
const files = ref([])
const results = ref([])

const formats = ['EPUB', 'TXT', 'HTML']
const deviceTypes = ['iPhone', 'iPad']
const defaultDeviceByType = {
  iPhone: 'iphone-16-pro',
  iPad: 'ipad-pro-11-m4'
}
const deviceCatalog = {
  iPhone: [
    { value: 'iphone-16-pro', label: 'iPhone 16 Pro', width: 402, height: 874 },
    { value: 'iphone-16-pro-max', label: 'iPhone 16 Pro Max', width: 440, height: 956 },
    { value: 'iphone-15', label: 'iPhone 15', width: 393, height: 852 }
  ],
  iPad: [
    { value: 'ipad-pro-11-m4', label: 'iPad Pro 11 英寸 (M4)', width: 834, height: 1210 },
    { value: 'ipad-pro-13-m4', label: 'iPad Pro 13 英寸 (M4)', width: 1032, height: 1376 },
    { value: 'ipad-mini-a17-pro', label: 'iPad mini (A17 Pro)', width: 744, height: 1133 }
  ]
}
const fontOptions = [
  { label: '微软雅黑', value: '"Microsoft YaHei", sans-serif' },
  { label: '苹方', value: '"PingFang SC", sans-serif' },
  { label: '思源黑体', value: '"Source Han Sans SC", "Noto Sans CJK SC", sans-serif' },
  { label: '思源宋体', value: '"Source Han Serif SC", "Noto Serif CJK SC", serif' },
  { label: '宋体', value: 'SimSun, serif' },
  { label: '楷体', value: 'KaiTi, serif' }
]
const progressColors = [
  { color: '#2f8f6b', percentage: 40 },
  { color: '#2d4a7c', percentage: 70 },
  { color: '#1f3764', percentage: 100 }
]
const emptyReaderPages = [
  {
    chapter: '等待导入',
    title: '尚未选择文档',
    paragraphs: ['上传 TXT、DOC、DOCX 或 PDF 后，解析出的内容会显示在这里。']
  }
]

const isTranslationWorkspace = computed(() => translationSections.has(activeSection.value))
const storageUsed = computed(() => Math.min(92, files.value.length * 12))
const freeSpace = computed(() => Math.max(1.6, 8.4 - files.value.length * 0.35).toFixed(1))
const todayCount = computed(() => results.value.length)
const deviceModelOptions = computed(() => deviceCatalog[deviceType.value] || deviceCatalog.iPhone)
const selectedDevice = computed(() => {
  return deviceModelOptions.value.find((item) => item.value === deviceModel.value) || deviceModelOptions.value[0]
})
const deviceClass = computed(() => (deviceType.value === 'iPad' ? 'reader-ipad' : 'reader-iphone'))
const themeClass = computed(() => {
  if (theme.value === '夜读') return 'reader-night'
  if (theme.value === '纸张白') return 'reader-paper'
  return 'reader-blue'
})
const progressText = computed(() => {
  if (converting.value) return '正在转换文档'
  return progress.value >= 100 ? '转换完成' : '等待开始转换'
})
const activeFile = computed(() => files.value.find((file) => file.id === activeFileId.value) || files.value[0])
const readerPages = computed(() => {
  if (activeFile.value?.paragraphs?.length) {
    return buildReaderPages(activeFile.value.title || activeFile.value.name, activeFile.value.paragraphs)
  }
  return activeFile.value?.pages?.length ? activeFile.value.pages : emptyReaderPages
})
const currentPageData = computed(() => readerPages.value[currentPage.value] || readerPages.value[0] || emptyReaderPages[0])
const readerStyle = computed(() => ({
  fontSize: `${fontSize.value}px`,
  fontFamily: fontFamily.value
}))
const readerFrameStyle = computed(() => {
  const device = selectedDevice.value
  const maxPreviewWidth = deviceType.value === 'iPad' ? 320 : 220
  const previewWidth = Math.min(device.width, maxPreviewWidth)
  return {
    '--device-width': device.width,
    '--device-height': device.height,
    '--device-preview-width': previewWidth
  }
})

const providerOptions = [
  { label: 'Mock 本地调试', value: 'mock' },
  { label: 'OpenAI Compatible', value: 'openai-compatible' },
  { label: 'DeepSeek Compatible', value: 'deepseek' },
  { label: 'Qwen Compatible', value: 'qwen' },
  { label: '自定义兼容接口', value: 'custom' }
]
const modelsByProvider = {
  mock: [{ label: 'mock-translation-v1', value: 'mock-translation-v1', context: '8K' }],
  'openai-compatible': [
    { label: 'gpt-4.1', value: 'gpt-4.1', context: '128K' },
    { label: 'gpt-4.1-mini', value: 'gpt-4.1-mini', context: '128K' },
    { label: 'gpt-4o', value: 'gpt-4o', context: '128K' }
  ],
  deepseek: [
    { label: 'deepseek-chat', value: 'deepseek-chat', context: '64K' },
    { label: 'deepseek-reasoner', value: 'deepseek-reasoner', context: '64K' }
  ],
  qwen: [
    { label: 'qwen-plus', value: 'qwen-plus', context: '128K' },
    { label: 'qwen-max', value: 'qwen-max', context: '32K' }
  ],
  custom: [{ label: '自定义模型', value: 'custom-model', context: '按接口配置' }]
}
const styleOptions = [
  { label: '通顺', value: 'PLAIN' },
  { label: '直译', value: 'LITERAL' },
  { label: '文学', value: 'LITERARY' },
  { label: '学术', value: 'ACADEMIC' }
]
const modelConfig = reactive({
  provider: 'mock',
  model: 'mock-translation-v1',
  baseUrl: '',
  apiKey: '',
  temperature: 0.2,
  maxContextTokens: 8000,
  concurrency: 1,
  retryCount: 2
})
const translationOptions = reactive({
  outputMode: 'CHINESE_ONLY',
  style: 'PLAIN',
  keepSourceText: false,
  segmentSize: 8
})
const ocrConfig = reactive({
  enabled: true,
  engine: 'paddleocr',
  languages: ['eng', 'chi_sim'],
  deskew: true,
  detectTables: true,
  preserveLayout: true,
  imagePreprocess: true,
  lowConfidenceThreshold: 78
})
const memoryConfig = reactive({
  enabled: true,
  matchThreshold: 82,
  retrievalWindow: 6,
  saveApprovedSegments: true,
  useBookContext: true,
  consistencyCheck: true,
  secondPassPolish: true
})
const translationFile = ref(null)
const creatingJob = ref(false)
const glossaryTerms = ref([
  { source: 'due process', target: '正当程序', note: '法律语境固定译法', protected: true },
  { source: 'federal government', target: '联邦政府', note: '美国政治文本', protected: false },
  { source: 'checks and balances', target: '制衡机制', note: '避免直译为检查和平衡', protected: true }
])
const ocrToggles = [
  { key: 'deskew', title: '自动纠偏', description: '修正文档扫描倾斜，减少断行误识别' },
  { key: 'detectTables', title: '表格识别', description: '保留表格单元关系，方便后续双语排版' },
  { key: 'preserveLayout', title: '版面还原', description: '识别标题、页眉页脚、脚注和段落层级' },
  { key: 'imagePreprocess', title: '图像增强', description: '降噪、提高清晰度并标记低置信片段' }
]
const memoryToggles = [
  { key: 'saveApprovedSegments', title: '保存已确认译文', description: '人工修订后的片段进入项目记忆库' },
  { key: 'useBookContext', title: '跨章节上下文', description: '检索前后章节的人名、称谓与核心设定' },
  { key: 'consistencyCheck', title: '一致性检查', description: '输出前检查同一术语、人名和语气是否统一' },
  { key: 'secondPassPolish', title: '二次润色', description: '先忠实翻译，再按风格统一中文表达' }
]
const productSuggestions = [
  { title: '分层提示词模板', description: '把系统规则、书籍风格、术语库、OCR 置信度分别注入，便于调试。' },
  { title: '低置信度人工队列', description: 'OCR 或模型不确定的句子进入复核列表，避免整本书静默出错。' },
  { title: '章节级质量报告', description: '记录术语命中、记忆复用率、重试次数和疑难句，方便回溯。' },
  { title: '隐私模式', description: '对姓名、邮箱、证件号做可逆脱敏，再送入云端模型。' }
]

loadStoredConfig()

const modelOptions = computed(() => modelsByProvider[modelConfig.provider] || modelsByProvider.custom)
const selectedModel = computed(() => modelOptions.value.find((item) => item.value === modelConfig.model) || modelOptions.value[0])
const outputModeLabel = computed(() => {
  const labels = {
    CHINESE_ONLY: '仅中文',
    BILINGUAL: '双语对照',
    ANNOTATED_ORIGINAL: '原文注释'
  }
  return labels[translationOptions.outputMode] || '仅中文'
})
const translationFileMeta = computed(() => {
  if (!translationFile.value) return ''
  return `${formatBytes(translationFile.value.size)} · ${translationFile.value.name.split('.').pop()?.toUpperCase() || 'FILE'}`
})
const glossaryReadyCount = computed(() => glossaryTerms.value.filter((term) => term.source && term.target).length)
const configScore = computed(() => {
  let score = 35
  if (modelConfig.model) score += 15
  if (modelConfig.provider === 'mock' || modelConfig.apiKey) score += 15
  if (ocrConfig.enabled) score += 10
  if (glossaryReadyCount.value > 0) score += 10
  if (memoryConfig.enabled) score += 10
  if (translationFile.value) score += 5
  return Math.min(score, 100)
})
const summaryCards = computed(() => [
  { label: '模型', value: selectedModel.value?.label || modelConfig.model },
  { label: '风格', value: styleOptions.find((item) => item.value === translationOptions.style)?.label || '通顺' },
  { label: '术语', value: `${glossaryReadyCount.value} 条` },
  { label: 'TM 阈值', value: memoryConfig.enabled ? `${memoryConfig.matchThreshold}%` : '关闭' }
])
const backendRequest = computed(() => ({
  providerConfig: {
    provider: modelConfig.provider,
    model: modelConfig.model,
    temperature: modelConfig.temperature,
    maxContextTokens: modelConfig.maxContextTokens,
    concurrency: modelConfig.concurrency,
    retryCount: modelConfig.retryCount
  },
  options: {
    outputMode: translationOptions.outputMode,
    style: translationOptions.style,
    keepSourceText: translationOptions.outputMode !== 'CHINESE_ONLY',
    glossary: glossaryTerms.value
      .filter((term) => term.source && term.target)
      .map((term) => `${term.source} => ${term.target}${term.note ? ` (${term.note})` : ''}`),
    protectedTerms: glossaryTerms.value.filter((term) => term.protected && term.source).map((term) => term.source),
    namingRules: Object.fromEntries(glossaryTerms.value.filter((term) => term.source && term.target).map((term) => [term.source, term.target]))
  }
}))
const payloadPreview = computed(() => JSON.stringify({
  ...backendRequest.value,
  frontendAdvanced: {
    ocr: ocrConfig,
    translationMemory: memoryConfig,
    segmentSize: translationOptions.segmentSize,
    baseUrl: modelConfig.baseUrl ? '[configured]' : ''
  }
}, null, 2))

function focusSection(section) {
  activeSection.value = section
  const panelMap = {
    convert: settingsPanel,
    preview: previewPanel,
    library: libraryPanel,
    model: modelPanel,
    ocr: ocrPanel,
    glossary: glossaryPanel,
    memory: memoryPanel
  }
  const panelKeyMap = {
    convert: 'settings',
    preview: 'preview',
    library: 'library',
    model: 'model',
    ocr: 'ocr',
    glossary: 'glossary',
    memory: 'memory'
  }
  highlightedPanel.value = ''
  setTimeout(() => {
    highlightedPanel.value = panelKeyMap[section] || ''
    panelMap[section]?.value?.scrollIntoView({ behavior: 'smooth', block: 'center' })
  })
  window.setTimeout(() => {
    if (highlightedPanel.value === panelKeyMap[section]) {
      highlightedPanel.value = ''
    }
  }, 1400)
}

function handleDeviceTypeChange(type) {
  deviceModel.value = defaultDeviceByType[type] || deviceModelOptions.value[0]?.value
}

function handleConvertFileChange(uploadFile) {
  parseUploadedFile(uploadFile)
}

async function parseUploadedFile(uploadFile) {
  const rawFile = uploadFile.raw
  const name = uploadFile.name || rawFile?.name
  if (!name) return

  const extension = name.split('.').pop()?.toLowerCase()
  if (!['doc', 'docx', 'txt', 'pdf'].includes(extension)) {
    ElMessage.warning('仅支持 .doc、.docx、.txt、.pdf 文件')
    return
  }

  if (files.value.some((file) => file.name === name)) {
    ElMessage.info('文件已在导入列表中')
    return
  }

  const size = rawFile?.size ? formatBytes(rawFile.size) : '待识别大小'
  const fileId = `${Date.now()}-${name}`
  files.value.push({
    id: fileId,
    name,
    rawFile,
    meta: `解析中 / ${size}`,
    status: '解析中',
    type: 'warning',
    title: name.replace(/\.[^.]+$/, ''),
    pages: [{ chapter: '解析中', title: name.replace(/\.[^.]+$/, ''), paragraphs: ['正在读取文档内容，请稍候。'] }]
  })
  selectFile(fileId)
  progress.value = Math.min(progress.value, 68)

  try {
    const parsedDocument = await parseDocument(rawFile, extension)
    updateFile(fileId, {
      meta: `${parsedDocument.metadata?.paragraphCount || parsedDocument.paragraphs.length} 段 / ${size}`,
      status: '已解析',
      type: 'success',
      title: parsedDocument.title || name.replace(/\.[^.]+$/, ''),
      paragraphs: parsedDocument.paragraphs,
      pages: buildReaderPages(parsedDocument.title || name, parsedDocument.paragraphs)
    })
    currentPage.value = 0
    ElMessage.success('文件内容已加载到预览')
  } catch (error) {
    updateFile(fileId, {
      meta: `解析失败 / ${size}`,
      status: '解析失败',
      type: 'danger',
      pages: [{ chapter: '解析失败', title: name.replace(/\.[^.]+$/, ''), paragraphs: [error.message || '文件解析失败'] }]
    })
    ElMessage.error(error.message || '文件解析失败')
  }
}

function removeFile(fileId) {
  files.value = files.value.filter((file) => file.id !== fileId)
  if (activeFileId.value === fileId) {
    activeFileId.value = files.value[0]?.id || ''
    currentPage.value = 0
  }
  ElMessage.success('已移除文件')
}

function clearFiles() {
  files.value = []
  activeFileId.value = ''
  progress.value = 0
  currentPage.value = 0
  ElMessage.success('导入列表已清空')
}

function selectFile(fileId) {
  activeFileId.value = fileId
  currentPage.value = 0
  activeSection.value = 'preview'
  highlightedPanel.value = 'preview'
}

function updateFile(fileId, changes) {
  files.value = files.value.map((file) => (file.id === fileId ? { ...file, ...changes } : file))
}

async function parseDocument(file, extension) {
  try {
    return await parseDocumentWithBackend(file)
  } catch (backendError) {
    if (extension === 'txt') return parseTextFileLocally(file)
    throw backendError
  }
}

async function parseDocumentWithBackend(file) {
  const formData = new FormData()
  formData.append('file', file)
  let response
  try {
    response = await fetch('/api/v1/documents/parse', { method: 'POST', body: formData })
  } catch (error) {
    throw new Error('后端暂不可达。Word / PDF 解析需要先启动 8090 后端服务。')
  }
  if (!response.ok) throw new Error(`后端解析请求失败：${response.status}`)
  const payload = await response.json()
  if (!payload.success) throw new Error(payload.message || '后端解析失败')
  return payload.data
}

async function parseTextFileLocally(file) {
  const content = await file.text()
  const paragraphs = content
    .split(/\r?\n\s*\r?\n|\r?\n/)
    .map((paragraph) => paragraph.trim())
    .filter(Boolean)
  if (paragraphs.length === 0) throw new Error('文件内容为空，无法生成预览')
  return {
    title: paragraphs[0].length <= 80 ? paragraphs[0] : file.name.replace(/\.[^.]+$/, ''),
    metadata: { paragraphCount: paragraphs.length },
    paragraphs
  }
}

function buildReaderPages(title, paragraphs) {
  const normalizedParagraphs = paragraphs?.length ? paragraphs : ['文件内容为空，暂无可预览段落。']
  const pageSize = smartBreaks.value ? 3 : normalizedParagraphs.length
  const pages = []
  for (let index = 0; index < normalizedParagraphs.length; index += pageSize) {
    pages.push({
      chapter: `第 ${pages.length + 1} 页`,
      title: index === 0 ? title : `${title}（续）`,
      paragraphs: normalizedParagraphs.slice(index, index + pageSize)
    })
  }
  return pages
}

async function simulateConvert() {
  if (converting.value) return
  if (files.value.length === 0) {
    ElMessage.warning('请先导入需要转换的文档')
    return
  }

  converting.value = true
  progress.value = 8
  try {
    const converted = []
    for (const file of files.value) {
      progress.value = Math.min(92, progress.value + Math.ceil(72 / files.value.length))
      converted.push(await convertFile(file))
    }
    results.value = converted
    files.value = files.value.map((file) => ({ ...file, status: '已转换', type: 'success' }))
    progress.value = 100
    if (notifyDone.value) {
      ElNotification.success({ title: '转换完成', message: `已生成 ${results.value.length} 个 ${format.value} 文件` })
    }
    if (autoDownload.value && results.value[0]) downloadResult(results.value[0])
  } catch (error) {
    ElMessage.error(error.message || '转换失败')
  } finally {
    converting.value = false
  }
}

async function convertFile(file) {
  if (file.rawFile) {
    try {
      return await convertFileWithBackend(file)
    } catch (error) {
      return createResult(file, true)
    }
  }
  return createResult(file, true)
}

async function convertFileWithBackend(file) {
  const formData = new FormData()
  formData.append('file', file.rawFile)
  formData.append('targetFormat', format.value)
  formData.append('options', new Blob([JSON.stringify(conversionOptions())], { type: 'application/json' }))
  const response = await fetch('/api/v1/conversions', { method: 'POST', body: formData })
  if (!response.ok) throw new Error(`后端转换请求失败：${response.status}`)
  const payload = await response.json()
  if (!payload.success) throw new Error(payload.message || '后端转换失败')
  return {
    id: `result-${file.id}`,
    name: payload.data.outputFileName,
    size: `${Math.max(1, Math.round(decodedContentSize(payload.data) / 1024))} KB / 后端生成`,
    content: decodeBackendContent(payload.data),
    mimeType: payload.data.mimeType
  }
}

function conversionOptions() {
  return {
    generateToc: toc.value,
    keepImages: keepImages.value,
    smartPageBreaks: smartBreaks.value,
    readerTheme: theme.value,
    fontSize: fontSize.value,
    fontFamily: fontFamily.value
  }
}

function createResult(file, fallback = false) {
  const baseName = file.name.replace(/\.[^.]+$/, '')
  const content = buildFallbackContent(file)
  const extension = format.value.toLowerCase()
  return {
    id: `result-${file.id}`,
    name: `${baseName}.${extension}`,
    size: `${Math.max(1, Math.round(content.length / 1024))} KB / ${fallback ? '本地生成' : `已适配 ${selectedDevice.value.label}`}`,
    content,
    mimeType: format.value === 'HTML' || format.value === 'EPUB' ? 'text/html;charset=utf-8' : 'text/plain;charset=utf-8'
  }
}

function buildFallbackContent(file) {
  const title = file.title || file.name
  const pages = file.paragraphs?.length ? buildReaderPages(title, file.paragraphs) : file.pages || []
  if (format.value === 'HTML' || format.value === 'EPUB') {
    return `<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><title>${escapeHtml(title)}</title><style>body{font-family:${sanitizeCssValue(fontFamily.value)};font-size:${fontSize.value}px;line-height:1.8;color:#172033;padding:32px;}p{margin:0 0 1em;}</style></head><body><h1>${escapeHtml(title)}</h1>${pages.flatMap((page) => page.paragraphs || []).map((paragraph) => `<p>${escapeHtml(paragraph)}</p>`).join('')}</body></html>`
  }
  const lines = [title, '', `字体：${fontFamily.value}`, `字号：${fontSize.value}`, `生成目录：${toc.value ? '是' : '否'}`, '']
  pages.forEach((page) => {
    lines.push(`# ${page.title}`)
    lines.push(...page.paragraphs)
    if (smartBreaks.value) lines.push('--- page break ---')
  })
  return lines.join('\n')
}

function exportAll() {
  if (results.value.length === 0) {
    ElMessage.warning('还没有可导出的文档')
    return
  }
  downloadBlob('readpaw-export-list.txt', results.value.map((item) => `${item.name} - ${item.size}`).join('\n'))
  ElMessage.success('导出清单已生成')
}

function downloadResult(item) {
  downloadBlob(item.name, item.content || `ReadPaw 导出文件\n文件名：${item.name}\n输出格式：${format.value}\n`, item.mimeType)
  ElMessage.success(`${item.name} 已开始下载`)
}

function saveConverterSettings() {
  showSettings.value = false
  ElMessage.success('偏好设置已保存')
}

function handleProviderChange(provider) {
  modelConfig.model = modelsByProvider[provider]?.[0]?.value || 'custom-model'
  if (provider === 'mock') {
    modelConfig.baseUrl = ''
    modelConfig.apiKey = ''
  }
}

function addGlossaryTerm() {
  glossaryTerms.value.push({ source: '', target: '', note: '', protected: false })
}

function removeGlossaryTerm(index) {
  glossaryTerms.value.splice(index, 1)
}

function handleTranslationFileChange(uploadFile) {
  translationFile.value = uploadFile.raw || null
}

function saveConfig() {
  localStorage.setItem(TRANSLATION_STORAGE_KEY, JSON.stringify(serializeConfig()))
  ElMessage.success('英译中参数已保存')
}

function loadStoredConfig() {
  try {
    const raw = localStorage.getItem(TRANSLATION_STORAGE_KEY)
    if (!raw) return
    const stored = JSON.parse(raw)
    Object.assign(modelConfig, stored.modelConfig || {})
    Object.assign(translationOptions, stored.translationOptions || {})
    Object.assign(ocrConfig, stored.ocrConfig || {})
    Object.assign(memoryConfig, stored.memoryConfig || {})
    if (Array.isArray(stored.glossaryTerms)) glossaryTerms.value = stored.glossaryTerms
  } catch (error) {
    console.warn('Failed to load translation config', error)
  }
}

function serializeConfig() {
  return {
    modelConfig,
    translationOptions,
    ocrConfig,
    memoryConfig,
    glossaryTerms: glossaryTerms.value
  }
}

function exportConfig() {
  downloadBlob('readpaw-translation-config.json', payloadPreview.value, 'application/json;charset=utf-8')
  ElMessage.success('配置 JSON 已导出')
}

async function copyPayload() {
  await navigator.clipboard.writeText(payloadPreview.value)
  ElMessage.success('请求 JSON 已复制')
}

function testConfiguration() {
  const issues = []
  if (modelConfig.provider !== 'mock' && !modelConfig.apiKey) issues.push('API Key')
  if (!modelConfig.model) issues.push('模型')
  if (ocrConfig.enabled && ocrConfig.languages.length === 0) issues.push('OCR 语言')
  if (issues.length) {
    ElMessage.warning(`请补充：${issues.join('、')}`)
    return
  }
  ElNotification.success({
    title: '参数可用',
    message: `将使用 ${selectedModel.value?.label || modelConfig.model}，术语库命中 ${glossaryReadyCount.value} 条。`
  })
}

async function createTranslationJob() {
  if (!translationFile.value) {
    ElMessage.warning('请先选择要翻译的英文原文')
    return
  }

  creatingJob.value = true
  try {
    const formData = new FormData()
    formData.append('file', translationFile.value)
    formData.append('request', new Blob([JSON.stringify(backendRequest.value)], { type: 'application/json' }))
    const response = await fetch('/api/v1/translations/jobs', { method: 'POST', body: formData })
    if (!response.ok) throw new Error(`后端请求失败：${response.status}`)
    const payload = await response.json()
    if (!payload.success) throw new Error(payload.message || '创建翻译任务失败')
    saveConfig()
    ElNotification.success({ title: '任务已创建', message: `任务 ID：${payload.data.id || payload.data.jobId || '已提交'}` })
  } catch (error) {
    ElMessage.error(error.message || '创建翻译任务失败，请确认后端服务已启动')
  } finally {
    creatingJob.value = false
  }
}

function decodeBackendContent(data) {
  if (data.contentEncoding === 'base64') return base64ToBytes(data.content || '')
  return data.content
}

function decodedContentSize(data) {
  if (data.contentEncoding === 'base64') return base64ToBytes(data.content || '').byteLength
  return data.content?.length || 0
}

function base64ToBytes(base64) {
  const binary = atob(base64)
  const bytes = new Uint8Array(binary.length)
  for (let index = 0; index < binary.length; index += 1) {
    bytes[index] = binary.charCodeAt(index)
  }
  return bytes
}

function downloadBlob(filename, content, mimeType = 'text/plain;charset=utf-8') {
  const blob = new Blob([content], { type: mimeType })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  link.click()
  URL.revokeObjectURL(url)
}

function formatBytes(size = 0) {
  if (size < 1024 * 1024) return `${Math.max(1, Math.round(size / 1024))} KB`
  return `${(size / 1024 / 1024).toFixed(2)} MB`
}

function escapeHtml(value) {
  return String(value ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')
}

function sanitizeCssValue(value) {
  return String(value || defaultFontFamily).replace(/[<>;{}]/g, '')
}
</script>
