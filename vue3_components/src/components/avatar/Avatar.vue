<script setup lang="ts">
import type AvatarProps from "@/components/avatar/AvatarProps";
import SizeStateEnum from "@/enums/SizeStateEnum";
import ShapeStateEnum from "@/enums/ShapeStateEnum";
import type AvatarEmits from "@/emits/AvatarEmits";
import { computed, ref } from "vue";
import { isNotEmpty } from "@/utils/function";
import VcIcon from "@/components/icon/Icon.vue";




defineOptions({
    name: 'VcAvatar',
})

const props = withDefaults(defineProps<AvatarProps>(), {
    size: SizeStateEnum.Medium,
    shape: ShapeStateEnum.Circle,
})

const emit = defineEmits<AvatarEmits>();

const avatarClass = computed(() => {
    return [
        'vc-avatar',
        typeof props.size === 'number' ?  props.size > 0 ? '' : `vc-avatar--${SizeStateEnum.Medium}` : `vc-avatar--${props.size}`,
        `vc-avatar--${props.shape}`,
    ];
});

const avatarStyle = computed(() => {
    return typeof props.size === 'number' && props.size > 0 ? {
        width: `${props.size}px`,
        height: `${props.size}px`,
    } : {};
});

const hasImage = computed(() => {
    return isNotEmpty(props.src);
});
const imgError = ref(false);

// A-03：兜底模式下若 alt 提供了可读文本，让根元素以 role="img" + aria-label 对外表达
const rootA11yAttrs = computed(() => {
    const isFallback = !hasImage.value || imgError.value;
    return isFallback && isNotEmpty(props.alt)
        ? { role: 'img', 'aria-label': props.alt ?? '' }
        : {};
});

const handleError = (event: Event) => {
    imgError.value = true;
    emit('error', event);
}
</script>

<template>
    <span class="vc-avatar" :class="avatarClass" :style="avatarStyle" v-bind="rootA11yAttrs">
        <img
            v-if="hasImage && !imgError"
            :src="src"
            :alt="alt ?? ''"
            class="vc-avatar__img"
            @error="handleError"
        />
        <span v-else-if="$slots.default" class="vc-avatar__text">
            <slot></slot>
        </span>
        <span v-else-if="icon || $slots.icon" class="vc-avatar__icon">
            <slot name="icon">
                <!-- 渲染 icon prop 对应的 SVG -->
                 <VcIcon v-if="icon" :name="icon!"></VcIcon>
            </slot>
        </span>
    </span>
</template>