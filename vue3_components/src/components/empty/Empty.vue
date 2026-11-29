<script setup lang="ts">
import type EmptyProps from '@/components/empty/EmptyProps';
import { isNotEmpty } from '@/utils/function';
import { computed } from 'vue';

defineOptions({
    name: 'VcEmpty',
})

const props = withDefaults(defineProps<EmptyProps>(), {
    description: '暂无数据',
})
const hasDescription = computed(()=>{
    return isNotEmpty(props.description);
})
const hasCustomImage = computed(()=>{
    return isNotEmpty(props.image);
})
const imageClass = computed(()=>{
    return [
        'vc-empty__image',
        {'vc-empty__image--default': !hasCustomImage.value}
    ]
})

const imageStyle = computed(()=>{
    return typeof props.imageSize === 'number' && props.imageSize > 0 ? {
        width: `${props.imageSize}px`,
        height: `${props.imageSize}px`,
    } : {}
})
</script>
<template>
    <div class="vc-empty" role="status">
        <div :class="imageClass" :style="imageStyle">
            <slot name="image">
                <img v-if="image" :src="image" alt=""
                 class="vc-empty__img" />
            </slot>
        </div>
        <div v-if="hasDescription" class="vc-empty__description">
            <slot name="description">{{ description }}</slot>
        </div>
        <div v-if="$slots.default" class="vc-empty__actions">
            <slot></slot>
        </div>
    </div>
</template>