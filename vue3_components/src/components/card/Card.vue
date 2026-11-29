<script setup lang="ts">
    import type CardProps  from '@/components/card/CardProps';
    import ShadowStateEnum from '@/enums/ShadowStateEnum';
    import { isNotEmpty } from '@/utils/function';
    import { computed, useSlots } from 'vue';
    import type CardEmits from '@/emits/CardEmits';

    defineOptions({
    name: 'VcCard'
    });

    const props = withDefaults(defineProps<CardProps>(), {
        shadow: ShadowStateEnum.Always,
        border: true,
        collapsible: false,
        collapsed: false,
        divider: false,
    });
    const emit = defineEmits<CardEmits>();

    function onToggle() {
        const next = !props.collapsed;
        emit('update:collapsed', next);
        emit('toggle', next);
    }

    const canCollapse = computed(() => props.collapsible && hasHeader.value);
    const isCollapsed = computed(() => canCollapse.value && props.collapsed);
    const cardClass = computed(() => {
        return [
            'vc-card',
            props.border ? 'vc-card--border' : 'vc-card--no-border',
            `vc-card--shadow-${props.shadow}`,
            {
                'vc-card--collapsed': isCollapsed.value,
            }
        ];
    });
    const isDivider = computed(() => props.divider && hasHeader.value);
    const headerClass = computed(() => {
        return [
            'vc-card__header',
            ...(isNotEmpty(props.headerClass) ? [props.headerClass] : []),
            {
                'vc-card__header--divider': isDivider.value,
            }
        ];
    });
    const slots = useSlots();
    const hasHeader = computed(() => {
        return isNotEmpty(props.title) || isNotEmpty(slots.title) || isNotEmpty(slots.extra);
    });



</script>

<template>
    <div :class="cardClass" role="article">
        <div
         v-if="hasHeader"
         :class="headerClass"
        >
            <div class="vc-card__title">
                <slot name="title">{{ title }}</slot>
            </div>
            <div v-if="$slots.extra" class="vc-card__extra">
                <slot name="extra"></slot>
            </div>
            <button
            v-if="canCollapse"
            type="button"
            class="vc-card__toggle"
            :aria-expanded="!isCollapsed"
            :aria-label="isCollapsed ? '展开' : '收起'"
            @click="onToggle"
        ></button>
        </div>
        <div v-if="!isCollapsed" class="vc-card__body" :style="bodyStyle">
            <slot></slot>
        </div>
    </div>

</template>
<style scoped lang="scss">
    @use '@/styles/variables.scss' as *;
    .vc-card__header--divider {
        border-bottom: 1px solid $color-border;
    }
</style>