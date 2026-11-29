import { mount } from '@vue/test-utils'
import { describe, it, expect } from 'vitest'
import VcTag from './Tag.vue'

describe('VcTag', () => {
    // 渲染与 DOM
    // B-01 根元素为 span，class 含 vc-tag，默认 slot 内容渲染在内部
    it('T-01: 根元素为 span 且 class 含 vc-tag，渲染 slot 文本', () => {
        const wrapper = mount(VcTag, {
            slots: { default: '标签' },
        })
        expect(wrapper.element.tagName).toBe('SPAN')
        expect(wrapper.classes()).toContain('vc-tag')
        expect(wrapper.text()).toContain('标签')
    })

    // B-02 type 非默认时 class 含 vc-tag--{type}
    it('T-02: type=success 时 class 含 vc-tag--success', () => {
        const wrapper = mount(VcTag, {
            props: { type: 'success' },
        })
        expect(wrapper.classes()).toContain('vc-tag--success')
    })

    // B-03 effect 非默认时 class 含 vc-tag--{effect}
    it('T-03: effect=plain 时 class 含 vc-tag--plain', () => {
        const wrapper = mount(VcTag, {
            props: { effect: 'plain' },
        })
        expect(wrapper.classes()).toContain('vc-tag--plain')
    })

    // B-04 round=true 时 class 含 vc-tag--round
    it('T-04: round=true 时 class 含 vc-tag--round', () => {
        const wrapper = mount(VcTag, {
            props: { round: true },
        })
        expect(wrapper.classes()).toContain('vc-tag--round')
    })

    // B-05 size 非默认时 class 含 vc-tag--{size}
    it('T-05: size=small 时 class 含 vc-tag--small', () => {
        const wrapper = mount(VcTag, {
            props: { size: 'small' },
        })
        expect(wrapper.classes()).toContain('vc-tag--small')
    })

    // B-06 disabled=true 时 class 含 vc-tag--disabled
    it('T-06: disabled=true 时 class 含 vc-tag--disabled', () => {
        const wrapper = mount(VcTag, {
            props: { disabled: true },
        })
        expect(wrapper.classes()).toContain('vc-tag--disabled')
    })

    // 自定义颜色
    // B-07 color 有值时背景色为该值，且不添加 type 色 class
    it('T-07: color 有值时背景色生效且不添加默认 type class', () => {
        const wrapper = mount(VcTag, {
            props: { color: '#f00' },
        })
        expect(wrapper.attributes('style')).toContain('background-color')
        expect(wrapper.classes()).not.toContain('vc-tag--info')
    })

    // 关闭
    // B-08 closable=true 时渲染关闭按钮
    it('T-08: closable=true 时存在关闭按钮', () => {
        const wrapper = mount(VcTag, {
            props: { closable: true },
        })
        expect(wrapper.find('.vc-tag__close').exists()).toBe(true)
    })

    // B-09 closable=false 时不渲染关闭按钮
    it('T-09: closable=false 时不存在关闭按钮', () => {
        const wrapper = mount(VcTag)
        expect(wrapper.find('.vc-tag__close').exists()).toBe(false)
    })

    // B-10 点击关闭按钮触发 close 事件
    it('T-10: 点击关闭按钮触发 close 事件', async () => {
        const wrapper = mount(VcTag, {
            props: { closable: true },
        })
        await wrapper.find('.vc-tag__close').trigger('click')
        expect(wrapper.emitted('close')).toBeTruthy()
    })

    // B-11 disabled=true 时点击关闭按钮不触发 close 事件
    it('T-11: disabled 时点击关闭按钮不触发 close', async () => {
        const wrapper = mount(VcTag, {
            props: { closable: true, disabled: true },
        })
        await wrapper.find('.vc-tag__close').trigger('click')
        expect(wrapper.emitted('close')).toBeFalsy()
    })

    // 内容
    // B-12 默认 slot 内容渲染在根元素内部
    it('T-12: 默认 slot 内容渲染在根元素内', () => {
        const wrapper = mount(VcTag, {
            slots: { default: '内容' },
        })
        expect(wrapper.text()).toContain('内容')
    })

    // E-01 color 与 type 同时传入时 color 优先，type 色 class 不添加
    it('T-13: color 与 type 同传时不添加 type 色 class', () => {
        const wrapper = mount(VcTag, {
            props: { type: 'success', color: '#f00' },
        })
        expect(wrapper.classes()).not.toContain('vc-tag--success')
    })

    // a11y
    // A-02 关闭按钮为原生 button 且有可访问名
    it('T-14: 关闭按钮为 button 且 aria-label 为 关闭', () => {
        const wrapper = mount(VcTag, {
            props: { closable: true },
        })
        const closeBtn = wrapper.find('.vc-tag__close')
        expect(closeBtn.element.tagName).toBe('BUTTON')
        expect(closeBtn.attributes('aria-label')).toBe('关闭')
    })

    // A-03 disabled 时关闭按钮 aria-disabled=true 且移出 tab 序列
    it('T-15: disabled 时关闭按钮 aria-disabled=true 且 tabindex=-1', () => {
        const wrapper = mount(VcTag, {
            props: { closable: true, disabled: true },
        })
        const closeBtn = wrapper.find('.vc-tag__close')
        expect(closeBtn.attributes('aria-disabled')).toBe('true')
        expect(closeBtn.attributes('tabindex')).toBe('-1')
    })
})
