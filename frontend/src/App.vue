<script setup>
import { ref, computed, nextTick, onMounted } from 'vue'
import { ChefHat, ImagePlus, Send, Plus, X, Utensils, Leaf, Clock3, Sparkles, ExternalLink, AlertCircle, History, Trash2, Brain, PanelLeftClose, PanelLeftOpen, WandSparkles } from 'lucide-vue-next'

const text = ref('')
const preferences = ref('2 人份，30 分钟内，少油少盐')
const file = ref(null)
const preview = ref('')
const loading = ref(false)
const result = ref(null)
const submitted = ref(null)
const error = ref('')
const chatBody = ref(null)
const stage = ref(0)
const conversations=ref([]), conversationId=ref(''), sidebarOpen=ref(true), generating=ref({})
const stageText = ['正在识别食材与新鲜度…','正在搜索真实菜谱…','正在进行营养与难度评分…','正在整理专属菜单…']
const canSend = computed(() => !!text.value.trim() || !!file.value)

async function compressImage(source) {
  if(source.type==='image/gif') return source
  const bitmap=await createImageBitmap(source)
  const maxSide=1600, scale=Math.min(1,maxSide/Math.max(bitmap.width,bitmap.height))
  const canvas=document.createElement('canvas');canvas.width=Math.round(bitmap.width*scale);canvas.height=Math.round(bitmap.height*scale)
  canvas.getContext('2d').drawImage(bitmap,0,0,canvas.width,canvas.height);bitmap.close()
  const blob=await new Promise(resolve=>canvas.toBlob(resolve,'image/jpeg',.82))
  return new File([blob],source.name.replace(/\.[^.]+$/,'.jpg'),{type:'image/jpeg'})
}
async function pick(e) {
  const f=e.target.files?.[0]; if(!f)return
  if(f.size>8*1024*1024){error.value='图片不能超过 8 MB';return}
  try{const optimized=await compressImage(f);clearImage();file.value=optimized;preview.value=URL.createObjectURL(optimized);error.value=''}
  catch{error.value='图片读取失败，请更换 JPG 或 PNG 图片'}
}
function clearImage(){if(preview.value)URL.revokeObjectURL(preview.value);file.value=null;preview.value=''}
async function refreshConversations(){const r=await fetch('/api/conversations');if(r.ok)conversations.value=await r.json()}
async function newChat(){const r=await fetch('/api/conversations',{method:'POST'});const c=await r.json();conversationId.value=c.id;text.value='';preferences.value='2 人份，30 分钟内，少油少盐';clearImage();result.value=null;submitted.value=null;error.value='';stage.value=0;await refreshConversations()}
async function openConversation(c){conversationId.value=c.id;const r=await fetch(`/api/conversations/${c.id}/turns`);const turns=await r.json();const last=turns.at(-1);if(last){submitted.value={text:last.userText,image:'',prefs:'历史会话'};result.value=JSON.parse(last.responseJson)}else{submitted.value=null;result.value=null}error.value='';if(innerWidth<700)sidebarOpen.value=false}
async function deleteConversation(c){await fetch(`/api/conversations/${c.id}`,{method:'DELETE'});if(conversationId.value===c.id)await newChat();else await refreshConversations()}
async function clearMemory(){if(!conversationId.value)return;await fetch(`/api/conversations/${conversationId.value}/memory`,{method:'DELETE'});result.value=null;submitted.value=null;error.value='';await refreshConversations()}
async function generateImage(recipe){generating.value[recipe.name]=true;try{const r=await fetch('/api/images/generate',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({dishName:recipe.name})});const d=await r.json();if(!r.ok)throw new Error(d.message);recipe.imageUrl=d.url}catch(e){error.value=e.message||'菜品图片生成失败'}finally{generating.value[recipe.name]=false}}
async function generateMissingImages(recipes){for(const recipe of recipes.filter(x=>!x.imageUrl))await generateImage(recipe)}
onMounted(async()=>{await refreshConversations();if(!conversations.value.length)await newChat();else conversationId.value=conversations.value[0].id})
async function scrollBottom(){await nextTick();chatBody.value?.scrollTo({top:chatBody.value.scrollHeight,behavior:'smooth'})}
async function send(){
  if(!canSend.value||loading.value)return
  submitted.value={text:text.value.trim(),image:preview.value,prefs:preferences.value}; result.value=null;error.value='';loading.value=true;stage.value=0
  const form=new FormData();form.append('conversationId',conversationId.value);form.append('ingredients',text.value);form.append('preferences',preferences.value);if(file.value)form.append('image',file.value)
  text.value=''; await scrollBottom()
  const timer=setInterval(()=>{if(stage.value<3)stage.value++;scrollBottom()},3000)
  try{const res=await fetch('/api/chef/analyze',{method:'POST',body:form});const data=await res.json();if(!res.ok)throw new Error(data.message||'分析失败');result.value=data;await refreshConversations();generateMissingImages(data.recipes)}
  catch(e){error.value=e.message||'服务暂时不可用，请稍后重试。你的输入已保留，可以再次发送'}
  finally{clearInterval(timer);loading.value=false;clearImage();scrollBottom()}
}
</script>

<template>
  <div class="app-layout">
   <aside class="history-panel" :class="{closed:!sidebarOpen}">
    <div class="history-head"><span><History :size="18"/>历史会话</span><button @click="sidebarOpen=false"><PanelLeftClose :size="18"/></button></div>
    <button class="side-new" @click="newChat"><Plus :size="17"/> 新建会话</button>
    <div class="conversation-list"><button v-for="c in conversations" :class="{active:c.id===conversationId}" @click="openConversation(c)"><span>{{c.title}}</span><small>{{new Date(c.updatedAt).toLocaleString('zh-CN',{month:'numeric',day:'numeric',hour:'2-digit',minute:'2-digit'})}}</small><i @click.stop="deleteConversation(c)"><Trash2 :size="13"/></i></button></div>
    <button class="memory-clear" @click="clearMemory"><Brain :size="16"/> 清空当前会话记忆</button>
   </aside>
   <div class="app-shell">
    <header class="topbar">
      <div class="brand"><button v-if="!sidebarOpen" class="sidebar-toggle" @click="sidebarOpen=true"><PanelLeftOpen :size="20"/></button><span class="brand-icon"><ChefHat :size="25"/></span><div><h1>AI 私人厨师</h1><p>上传食材图片，获取个性化食谱推荐</p></div></div>
    </header>

    <main class="chat-card">
      <div ref="chatBody" class="chat-body">
        <section v-if="!submitted&&!loading&&!result" class="empty-state">
          <span class="empty-icon"><Utensils :size="48"/></span>
          <h2>上传食材图片开始吧</h2>
          <p>我会帮您识别食材并推荐食谱</p>
          <div class="quick"><button @click="text='番茄、鸡蛋、豆腐'">番茄 · 鸡蛋 · 豆腐</button><button @click="text='鸡胸肉、西兰花、胡萝卜'">低脂健身餐</button></div>
        </section>

        <template v-else>
          <div v-if="submitted" class="message user-message">
            <div class="bubble user-bubble"><img v-if="submitted.image" :src="submitted.image" alt="用户上传的食材"/><p v-if="submitted.text">{{submitted.text}}</p><small>{{submitted.prefs}}</small></div>
            <span class="avatar user-avatar">我</span>
          </div>
          <div v-if="loading" class="message chef-message">
            <span class="avatar chef-avatar"><ChefHat :size="19"/></span>
            <div class="bubble thinking"><span class="dots"><i></i><i></i><i></i></span><div><b>AI 私厨正在研究</b><p>{{stageText[stage]}}</p></div></div>
          </div>
          <div v-if="error" class="message chef-message">
            <span class="avatar chef-avatar"><ChefHat :size="19"/></span><div class="bubble error-bubble"><AlertCircle :size="18"/><span>{{error}}</span></div>
          </div>
          <div v-if="result" class="message chef-message result-message">
            <span class="avatar chef-avatar"><ChefHat :size="19"/></span>
            <div class="bubble result-bubble">
              <div class="answer-title"><span>为你找到 {{result.recipes.length}} 道合适的菜</span><small>已完成食材识别、联网检索与智能评分</small></div>
              <div class="ingredients"><b>识别到的食材</b><span v-for="x in result.ingredients">{{x.name}} · {{x.estimatedAmount}} <em>{{x.freshness}}</em></span></div>
              <article v-for="(r,i) in result.recipes" class="recipe-card">
                <div class="recipe-image" :style="r.imageUrl?{backgroundImage:`url(${r.imageUrl})`}:{}"><ChefHat v-if="!r.imageUrl&&!generating[r.name]" :size="34"/><span>#{{i+1}}</span><div v-if="generating[r.name]" class="image-loading"><i></i>AI 绘制中</div><button class="generate-image" @click="generateImage(r)" :disabled="generating[r.name]"><WandSparkles :size="13"/>{{r.imageUrl?'重新生成':'AI生成菜品图'}}</button></div>
                <div class="recipe-info"><div class="recipe-heading"><h3>{{r.name}}</h3><strong>{{r.totalScore}}<small>分</small></strong></div><p>{{r.description}}</p>
                  <div class="metrics"><span><Leaf :size="14"/>营养 {{r.nutritionScore}}</span><span><Sparkles :size="14"/>易做 {{r.difficultyScore}}</span><span><Clock3 :size="14"/>{{r.cookingTime}}</span></div>
                  <details><summary>查看完整做法</summary><div class="steps"><b>准备食材</b><p>{{r.ingredients.join('、')}}</p><b>烹饪步骤</b><ol><li v-for="s in r.steps">{{s}}</li></ol></div></details>
                  <a v-if="r.sourceUrl" :href="r.sourceUrl" target="_blank" rel="noreferrer">查看菜谱来源 <ExternalLink :size="13"/></a>
                </div>
              </article>
              <p class="safety">食品安全提示：{{result.safetyNote}}</p>
              <details v-if="result.knowledgeSources?.length"><summary>查看知识库来源（{{result.knowledgeSources.length}}）</summary><div class="steps"><div v-for="s in result.knowledgeSources"><b>{{s.fileName}} · {{s.chunkId}} · {{Number(s.score).toFixed(3)}}</b><p>{{s.content}}</p></div></div></details>
            </div>
          </div>
        </template>
      </div>

      <div class="composer-wrap">
        <div v-if="preview" class="preview"><img :src="preview" alt="待发送图片"/><button @click="clearImage"><X :size="14"/></button></div>
        <div class="preference-row"><span>用餐偏好</span><input v-model="preferences" placeholder="人数、口味、忌口、时间…"/></div>
        <div class="composer">
          <label class="image-button" title="上传食材图片"><ImagePlus :size="22"/><input type="file" accept="image/*" @change="pick"/></label>
          <textarea v-model="text" rows="1" placeholder="描述你有的食材…" @keydown.enter.exact.prevent="send"></textarea>
          <button class="send-button" :disabled="!canSend||loading" @click="send"><Send :size="20"/></button>
        </div>
        <p class="hint">Enter 发送 · 支持 JPG / PNG · 大图会自动压缩 · 食材状态判断仅供参考</p>
      </div>
    </main>
   </div>
  </div>
</template>
