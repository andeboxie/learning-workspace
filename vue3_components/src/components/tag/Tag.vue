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
