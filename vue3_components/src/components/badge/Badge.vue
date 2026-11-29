<script setup lang="ts" >
import type BadgeProps from '@/components/badge/BadgeProps';
import BadgeTypeEnum from '@/enums/BadgeTypeEnum';
import { computed } from 'vue';

defineOptions({
    name: 'VcBadge',
})
const props = withDefaults(defineProps<BadgeProps>(), {
   hidden: false,
   dot: false,
   type: BadgeTypeEnum.Danger,
   showZero: false
})

const contentClass = computed(() => {
    return [
        'vc-badge__content',
        `vc-badge__content--${props.type}`,
        {
            'vc-badge__content--dot': props.dot,
        }
    ];
})

const showBadge = computed(() => {
    const hasValue = props.value !== undefined && props.value !== null;
    return !props.hidden && (props.dot || (hasValue && (props.showZero || props.value !== 0)));
})

const displayValue = computed(() => {
    if (props.dot) {
        return '';
    }
    if (typeof props.value === 'number' && props.max !== undefined
        && props.max > 0 && props.value > props.max
    ) {
        return `${props.max}+`;
    }
    return props.value;
})
</script>
<template>
    <span class="vc-badge">
        <slot></slot>
        <span
            v-if="showBadge"
            :class="contentClass"
            role="status"
            :aria-label="dot ? '有新消息' : undefined"
        >
            <slot name="value">{{ displayValue }}</slot>
        </span>
    </span>
</template>

<style lang="scss" scoped>
    .vc-badge {
        position: relative;

        &__content {
            position: absolute;
            top: 0;
            right: 0;
        }
    }
</style>