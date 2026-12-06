<script setup lang="ts">
import type TagProps from '@/components/tag/TagProps';
import SizeStateEnum from '@/enums/SizeStateEnum';
import TagEnum from '@/enums/TagEnum';
import EffectEnum from '@/enums/EffectEnum';
import { computed } from 'vue';
import type TagEmits from '@/emits/TagEmits';

defineOptions({
    name:'VcTag'
})

const props = withDefaults(defineProps<TagProps>(), {
    type: TagEnum.Info,
    closable: false,
    effect: EffectEnum.Light,
    round: false,
    size: SizeStateEnum.Medium,
    disabled: false,
})

const tagClasses = computed(() => {
    return [
			!props.color && props.type !== TagEnum.Info ? `vc-tag--${props.type}` : null,
			props.effect !== EffectEnum.Light ? `vc-tag--${props.effect}` : null,
			props.size !== SizeStateEnum.Medium ? `vc-tag--${props.size}` : null,
			{'vc-tag--round': props.round},
			{'vc-tag--disabled': props.disabled},
		];
})

const tagStyle = computed(() => {
	if(props.color) {
		return {
        backgroundColor: props.color,
    }
	}
	return {};
})
const emit = defineEmits<TagEmits>();

function handleClose(event: MouseEvent) {
	if(props.disabled || !props.closable) {
		return;
	}
	emit('close', event);
}
</script>
<template>
    <span class="vc-tag" :class="tagClasses" :style="tagStyle" role="status" >
        <slot name="icon"></slot>
				<slot></slot>
        <button
            v-if="closable"
            type="button"
            :class="{'vc-tag__close': closable}"
            aria-label="关闭"
            :aria-disabled="disabled"
            :tabindex="disabled ? -1 : 0"
            @click="handleClose"
        ></button>
    </span>
</template>

<style scoped lang="scss">
/** 标签视觉层：类型色、三种风格、尺寸、圆角、关闭叉号（README 实现提示：叉号由样式层承担） */
@use '../../styles/variables.scss' as *;

.vc-tag {
    display: inline-flex;
    align-items: center;
    gap: $spacing-xs;
    box-sizing: border-box;
    height: 24px;
    padding: 0 $spacing-sm;
    font-size: $font-size-small;
    white-space: nowrap;
    border: 1px solid transparent;
    border-radius: $radius-sm;
    transition: background-color $transition-fast, border-color $transition-fast, color $transition-fast;

    /* info 是默认 type，不加修饰 class，基底直接承担 info 色 */
    color: $color-muted;
    background-color: rgba($color-muted, 0.1);
    border-color: rgba($color-muted, 0.3);
}

@each $name, $type-color in (
    primary: $color-primary,
    success: $color-success,
    warning: $color-warning,
    danger: $color-danger,
) {
    .vc-tag--#{$name} {
        color: $type-color;
        background-color: rgba($type-color, 0.1);
        border-color: rgba($type-color, 0.3);
    }

    .vc-tag--#{$name}.vc-tag--dark {
        color: #fff;
        background-color: $type-color;
        border-color: $type-color;
    }

    .vc-tag--#{$name}.vc-tag--plain {
        color: $type-color;
        background-color: transparent;
        border-color: $type-color;
    }
}

.vc-tag--dark {
    color: #fff;
    background-color: $color-muted;
    border-color: $color-muted;
}

.vc-tag--plain {
    color: $color-muted;
    background-color: transparent;
    border-color: $color-muted;
}

.vc-tag--small {
    height: 20px;
    padding: 0 $spacing-xs;
}

.vc-tag--large {
    height: 28px;
    padding: 0 $spacing-md;
    font-size: $font-size-body;
}

.vc-tag--round {
    border-radius: 999px;
}

.vc-tag--disabled {
    cursor: not-allowed;
}

.vc-tag--disabled .vc-tag__close {
    pointer-events: none;
}

.vc-tag__close {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    box-sizing: border-box;
    width: 14px;
    height: 14px;
    margin-left: $spacing-xs;
    padding: 0;
    font-size: $font-size-small;
    line-height: 1;
    color: inherit;
    cursor: pointer;
    background-color: transparent;
    border: 0;

    &::before {
        content: '\00d7';
    }

    &:hover {
        opacity: 0.7;
    }
}
</style>
