import { mount } from '@vue/test-utils'
import { describe, it, expect } from 'vitest'
import VcBadge from './Badge.vue'

describe('VcBadge', () => {
    describe('渲染与 DOM', () => {
        // B-01 根元素为 span，class 含 vc-badge
        it('T-01: 根元素为 span 且 class 含 vc-badge', () => {
            const wrapper = mount(VcBadge, {
                props: { value: 0 },
            })
            expect(wrapper.element.tagName).toBe('SPAN')
            expect(wrapper.classes()).toContain('vc-badge')
        })

        // B-02 默认 slot 内容渲染在根元素内部
        it('T-02: 默认 slot 文本渲染在根元素内部', () => {
            const wrapper = mount(VcBadge, {
                props: { value: 0 },
                slots: { default: '消息' },
            })
            expect(wrapper.text()).toContain('消息')
        })

        // B-03 徽章节点 class 含 vc-badge__content 与 vc-badge__content--{type}
        it('T-03: value=5 时徽章节点含 vc-badge__content 与 vc-badge__content--danger', () => {
            const wrapper = mount(VcBadge, {
                props: { value: 5 },
            })
            const content = wrapper.find('.vc-badge__content')
            expect(content.exists()).toBe(true)
            expect(content.classes()).toContain('vc-badge__content--danger')
        })
    })

    describe('显示规则', () => {
        // B-04 dot=true 时只渲染圆点，不显示 value 文本
        it('T-04: dot=true 时徽章含 vc-badge__content--dot 且不显示 value 文本', () => {
            const wrapper = mount(VcBadge, {
                props: { dot: true, value: 5 },
            })
            const content = wrapper.find('.vc-badge__content')
            expect(content.exists()).toBe(true)
            expect(content.classes()).toContain('vc-badge__content--dot')
            expect(content.text()).not.toContain('5')
        })

        // B-05 hidden=true 时不渲染徽章节点
        it('T-05: hidden=true 时不渲染徽章节点', () => {
            const wrapper = mount(VcBadge, {
                props: { value: 5, hidden: true },
            })
            expect(wrapper.find('.vc-badge__content').exists()).toBe(false)
        })

        // B-06 value 为数字 0 且 showZero=false 时不渲染徽章节点
        it('T-06: value=0 且 showZero=false 时不渲染徽章节点', () => {
            const wrapper = mount(VcBadge, {
                props: { value: 0, showZero: false },
            })
            expect(wrapper.find('.vc-badge__content').exists()).toBe(false)
        })

        // B-07 数字且 value > max 时显示 {max}+
        it('T-07: value=100 且 max=99 时显示 99+', () => {
            const wrapper = mount(VcBadge, {
                props: { value: 100, max: 99 },
            })
            expect(wrapper.find('.vc-badge__content').text()).toBe('99+')
        })

        // B-08 value 为字符串时直接显示，max 不生效
        it('T-08: value 为字符串时直接显示该字符串', () => {
            const wrapper = mount(VcBadge, {
                props: { value: 'new' },
            })
            expect(wrapper.find('.vc-badge__content').text()).toBe('new')
        })
    })

    describe('位置', () => {
        // B-09 徽章标记位于主体内容右上角（绝对定位，CSS 控制）
        // 注：jsdom 不加载 SFC scoped 样式，无法自动验证 CSS 绝对定位；
        // Badge.vue 已通过 <style scoped> 实现 vc-badge__content 的 position: absolute + top/right: 0，
        // 需在真机浏览器中人工核对 B-09 的视觉效果
        it.skip('T-09: 徽章节点通过 scoped CSS 实现绝对定位至右上角（jsdom 无法自动验证，人工核对 B-09）', () => {
            // 占位：jsdom 环境下无法读取 scoped CSS 计算值，跳过
        })
    })

    describe('自定义内容', () => {
        // B-10 value slot 覆盖 value prop
        it('T-10: 提供 value slot 时覆盖 value prop 的渲染内容', () => {
            const wrapper = mount(VcBadge, {
                props: { value: 5 },
                slots: { value: '自定义' },
            })
            const content = wrapper.find('.vc-badge__content')
            expect(content.text()).toBe('自定义')
            expect(content.text()).not.toContain('5')
        })
    })

    describe('边界条件', () => {
        // E-01 dot=true 且 value 有值时仍只显示圆点
        it('T-11: dot=true 且 value 有值时文本不含 value', () => {
            const wrapper = mount(VcBadge, {
                props: { dot: true, value: 5 },
            })
            expect(wrapper.find('.vc-badge__content').text()).not.toContain('5')
        })

        // E-02 value 为 undefined 且 dot=false 时不渲染徽章节点
        it('T-12: value=undefined 时不渲染徽章节点', () => {
            const wrapper = mount(VcBadge, {
                props: { value: undefined, dot: false },
            })
            expect(wrapper.find('.vc-badge__content').exists()).toBe(false)
        })

        // E-03 max 为 0 时 max 规则不生效
        it('T-13: max=0 时直接显示 value', () => {
            const wrapper = mount(VcBadge, {
                props: { value: 5, max: 0 },
            })
            expect(wrapper.find('.vc-badge__content').text()).toBe('5')
        })

        // E-04 value 为负数时直接显示该负数
        it('T-14: value 为负数时直接显示', () => {
            const wrapper = mount(VcBadge, {
                props: { value: -3, max: 99 },
            })
            expect(wrapper.find('.vc-badge__content').text()).toBe('-3')
        })

        // B-06 value 为数字 0 且 showZero=true 时渲染并显示 0
        it('T-15: value=0 且 showZero=true 时显示 0', () => {
            const wrapper = mount(VcBadge, {
                props: { value: 0, showZero: true },
            })
            const content = wrapper.find('.vc-badge__content')
            expect(content.exists()).toBe(true)
            expect(content.text()).toBe('0')
        })
    })

    describe('a11y', () => {
        // A-01 徽章标记节点带 role=status
        it('T-16: 徽章节点 role 为 status', () => {
            const wrapper = mount(VcBadge, {
                props: { value: 5 },
            })
            expect(wrapper.find('.vc-badge__content').attributes('role')).toBe('status')
        })

        // A-03 dot 模式下徽章节点带 aria-label
        it('T-17: dot=true 时徽章节点 aria-label 为 有新消息', () => {
            const wrapper = mount(VcBadge, {
                props: { dot: true, value: 5 },
            })
            expect(wrapper.find('.vc-badge__content').attributes('aria-label')).toBe('有新消息')
        })
    })

    describe('补充用例', () => {
        // B-04 / E-02 dot=true 时不受 value 影响，value=0 仍渲染圆点
        it('T-18: dot=true 且 value=0 时仍渲染徽章节点且不显示 0', () => {
            const wrapper = mount(VcBadge, {
                props: { dot: true, value: 0 },
            })
            const content = wrapper.find('.vc-badge__content')
            expect(content.exists()).toBe(true)
            expect(content.classes()).toContain('vc-badge__content--dot')
            expect(content.text()).not.toContain('0')
        })
    })
})
