<template>
  <view class="dictionary-page">
    <view class="search-section">
      <view class="search-box">
        <text class="search-icon">🔍</text>
        <input 
          class="search-input" 
          v-model="searchText" 
          placeholder="搜索汉字" 
          maxlength="1"
          @confirm="onSearch"
        />
        <text class="search-clear" v-if="searchText" @click="clearSearch">✕</text>
      </view>
    </view>
    
    <view class="category-section">
      <scroll-view scroll-x class="category-scroll">
        <view 
          class="category-item" 
          v-for="cat in categories" 
          :key="cat.id"
          :class="{ active: currentCategory === cat.id }"
          @click="selectCategory(cat.id)"
        >
          <text class="category-name">{{ cat.name }}</text>
        </view>
      </scroll-view>
    </view>
    
    <view class="characters-grid">
      <view 
        class="character-card" 
        v-for="char in filteredCharacters" 
        :key="char"
        @click="selectCharacter(char)"
      >
        <view class="character-main">
          <text class="character-text">{{ char }}</text>
        </view>
        <view class="character-info">
          <text class="stroke-count">{{ getStrokeCount(char) }}笔</text>
          <text class="stroke-order">{{ getStrokeOrder(char) }}</text>
        </view>
      </view>
    </view>
    
    <view class="empty-state" v-if="filteredCharacters.length === 0">
      <text class="empty-icon">📖</text>
      <text class="empty-text">暂无相关汉字</text>
      <text class="empty-hint">请尝试其他搜索关键词</text>
    </view>
  </view>
</template>

<script lang="ts">
import { defineComponent, ref, computed, onMounted } from 'vue'

interface Category {
  id: string
  name: string
  characters: string[]
}

const characterTemplates: Record<string, { count: number; order: string }> = {
  '一': { count: 1, order: '横' },
  '二': { count: 2, order: '横、横' },
  '三': { count: 3, order: '横、横、横' },
  '十': { count: 2, order: '横、竖' },
  '人': { count: 2, order: '撇、捺' },
  '大': { count: 3, order: '横、撇、捺' },
  '天': { count: 4, order: '横、横、撇、捺' },
  '上': { count: 3, order: '竖、横、横' },
  '下': { count: 3, order: '横、竖、点' },
  '中': { count: 4, order: '竖、横折、横、竖' },
  '口': { count: 3, order: '竖、横折、横' },
  '日': { count: 4, order: '竖、横折、横、横' },
  '月': { count: 4, order: '撇、横折钩、横、横' },
  '水': { count: 4, order: '竖钩、横撇、撇、捺' },
  '火': { count: 4, order: '点、撇、撇、捺' },
  '木': { count: 4, order: '横、竖、撇、捺' },
  '土': { count: 3, order: '横、竖、横' },
  '王': { count: 4, order: '横、横、竖、横' },
  '小': { count: 3, order: '竖钩、撇、点' },
  '山': { count: 3, order: '竖、竖折、竖' }
}

export default defineComponent({
  name: 'DictionaryPage',
  setup() {
    const searchText = ref('')
    const currentCategory = ref('all')
    
    const categories = ref<Category[]>([
      { id: 'all', name: '全部', characters: [] },
      { id: 'number', name: '数字', characters: ['一', '二', '三', '十'] },
      { id: 'nature', name: '自然', characters: ['日', '月', '水', '火', '山', '木', '土'] },
      { id: 'body', name: '人体', characters: ['人', '大', '小', '口'] },
      { id: 'direction', name: '方位', characters: ['上', '下', '中', '天'] }
    ])
    
    const allCharacters = computed(() => {
      return Object.keys(characterTemplates)
    })
    
    const filteredCharacters = computed(() => {
      let result: string[]
      
      if (currentCategory.value === 'all') {
        result = [...allCharacters.value]
      } else {
        const category = categories.value.find(c => c.id === currentCategory.value)
        result = category ? category.characters : []
      }
      
      if (searchText.value) {
        result = result.filter(char => char.includes(searchText.value))
      }
      
      return result
    })
    
    const getStrokeCount = (char: string): number => {
      return characterTemplates[char]?.count || 0
    }
    
    const getStrokeOrder = (char: string): string => {
      return characterTemplates[char]?.order || ''
    }
    
    const selectCategory = (categoryId: string) => {
      currentCategory.value = categoryId
    }
    
    const onSearch = () => {
      console.log('搜索:', searchText.value)
    }
    
    const clearSearch = () => {
      searchText.value = ''
    }
    
    const selectCharacter = (char: string) => {
      uni.setStorageSync('selectedCharacter', char)
      uni.switchTab({
        url: '/pages/practice/practice'
      })
    }
    
    return {
      searchText,
      currentCategory,
      categories,
      filteredCharacters,
      getStrokeCount,
      getStrokeOrder,
      selectCategory,
      onSearch,
      clearSearch,
      selectCharacter
    }
  }
})
</script>

<style scoped lang="scss">
.dictionary-page {
  min-height: 100vh;
  background-color: #F5F5F5;
}

.search-section {
  padding: 20rpx;
  background-color: #FFFFFF;
}

.search-box {
  display: flex;
  align-items: center;
  background-color: #F5F5F5;
  border-radius: 40rpx;
  padding: 16rpx 24rpx;
}

.search-icon {
  font-size: 28rpx;
  margin-right: 16rpx;
}

.search-input {
  flex: 1;
  font-size: 28rpx;
  color: #333333;
}

.search-clear {
  font-size: 24rpx;
  color: #999999;
  padding: 0 10rpx;
}

.category-section {
  background-color: #FFFFFF;
  padding: 10rpx 0;
  border-top: 1rpx solid #F0F0F0;
}

.category-scroll {
  white-space: nowrap;
  padding: 0 20rpx;
}

.category-item {
  display: inline-block;
  padding: 16rpx 32rpx;
  margin-right: 16rpx;
  border-radius: 30rpx;
  background-color: #F5F5F5;
  
  &.active {
    background: linear-gradient(135deg, #4A90D9 0%, #357ABD 100%);
    
    .category-name {
      color: #FFFFFF;
    }
  }
}

.category-name {
  font-size: 26rpx;
  color: #666666;
}

.characters-grid {
  display: flex;
  flex-wrap: wrap;
  padding: 20rpx;
  gap: 20rpx;
}

.character-card {
  width: calc(50% - 10rpx);
  background-color: #FFFFFF;
  border-radius: 16rpx;
  padding: 24rpx;
  box-sizing: border-box;
  box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.05);
}

.character-card:active {
  transform: scale(0.98);
  background-color: #F8F8F8;
}

.character-main {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 120rpx;
  margin-bottom: 16rpx;
  background: linear-gradient(135deg, #F8F9FA 0%, #E9ECEF 100%);
  border-radius: 12rpx;
}

.character-text {
  font-size: 64rpx;
  font-weight: bold;
  color: #333333;
}

.character-info {
  display: flex;
  flex-direction: column;
}

.stroke-count {
  font-size: 24rpx;
  color: #4A90D9;
  margin-bottom: 6rpx;
}

.stroke-order {
  font-size: 22rpx;
  color: #999999;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 100rpx 40rpx;
}

.empty-icon {
  font-size: 80rpx;
  margin-bottom: 24rpx;
}

.empty-text {
  font-size: 32rpx;
  color: #666666;
  margin-bottom: 12rpx;
}

.empty-hint {
  font-size: 26rpx;
  color: #999999;
}
</style>
