import { mount } from '@vue/test-utils'
import { describe, it, expect } from 'vitest'
import VcEmpty from './Empty.vue'

describe('VcEmpty', () => {
    // 渲染与 DOM
    // B-01 根元素为 div，class 含 vc-empty
    it('T-01: 根元素为 div 且 class 含 vc-empty', () => {
        const wrapper = mount(VcEmpty)
        expect(wrapper.element.tagName).toBe('DIV')
        expect(wrapper.classes()).toContain('vc-empty')
    })

    // B-02 图片节点 class 含 vc-empty__image
    it('T-02: 图片节点存在且 class 含 vc-empty__image', () => {
        const wrapper = mount(VcEmpty)
        expect(wrapper.find('.vc-empty__image').exists()).toBe(true)
    })

    // B-03 描述节点 class 含 vc-empty__description
    it('T-03: 描述节点存在且 class 含 vc-empty__description', () => {
        const wrapper = mount(VcEmpty)
        expect(wrapper.find('.vc-empty__description').exists()).toBe(true)
    })

    // B-04 提供 default slot 时渲染底部操作区
    it('T-04: 提供 default slot 时操作区存在且含按钮', () => {
        const wrapper = mount(VcEmpty, {
            slots: { default: '<button>重试</button>' },
        })
        expect(wrapper.find('.vc-empty__actions').exists()).toBe(true)
        expect(wrapper.find('.vc-empty__actions button').exists()).toBe(true)
    })

    // 图片
    // B-05 image 有值时渲染 img 元素，src 为传入值
    it('T-05: image 有值时渲染 img 且 src 正确', () => {
        const wrapper = mount(VcEmpty, {
            props: { image: 'empty.png' },
        })
        expect(wrapper.find('img').exists()).toBe(true)
        expect(wrapper.find('img').attributes('src')).toBe('empty.png')
    })

    // B-06 image 无值时渲染默认占位元素
    it('T-06: 无 image 时存在默认占位元素', () => {
        const wrapper = mount(VcEmpty)
        expect(wrapper.find('.vc-empty__image--default').exists()).toBe(true)
    })

    // B-07 imageSize 有值时图片元素 style 宽高均为该值
    it('T-07: imageSize=80 时图片 style 宽高均为 80px', () => {
        const wrapper = mount(VcEmpty, {
            props: { image: 'a.png', imageSize: 80 },
        })
        const el = wrapper.find('.vc-empty__image').element as HTMLElement
        expect(el.style.width).toBe('80px')
        expect(el.style.height).toBe('80px')
    })

    // B-08 image slot 优先级最高，覆盖 image prop 与默认占位
    it('T-08: image slot 覆盖默认占位，仅渲染 slot 内容', () => {
        const wrapper = mount(VcEmpty, {
            slots: { image: '<i>icon</i>' },
        })
        const imageNode = wrapper.find('.vc-empty__image')
        // 精确断言只渲染一份 slot 内容，防止 slot 重复声明导致的双份渲染
        expect(imageNode.text()).toBe('icon')
        expect(wrapper.find('img').exists()).toBe(false)
    })

    // 描述
    // B-09 description 有值时渲染描述文本
    it('T-09: description 有值时渲染描述文本', () => {
        const wrapper = mount(VcEmpty, {
            props: { description: '暂无记录' },
        })
        expect(wrapper.find('.vc-empty__description').text()).toContain('暂无记录')
    })

    // B-10 description slot 覆盖 description prop
    it('T-10: description slot 覆盖 description prop', () => {
        const wrapper = mount(VcEmpty, {
            props: { description: '暂无数据' },
            slots: { description: '<span>自定义</span>' },
        })
        const desc = wrapper.find('.vc-empty__description')
        expect(desc.text()).toContain('自定义')
        expect(desc.text()).not.toContain('暂无数据')
    })

    // B-11 description 为空字符串时不渲染描述节点
    it('T-11: description 为空字符串时描述节点不存在', () => {
        const wrapper = mount(VcEmpty, {
            props: { description: '' },
        })
        expect(wrapper.find('.vc-empty__description').exists()).toBe(false)
    })

    // B-09 无 description 时使用默认文案
    it('T-12: 无 description 时描述为默认文案 暂无数据', () => {
        const wrapper = mount(VcEmpty)
        expect(wrapper.find('.vc-empty__description').text()).toContain('暂无数据')
    })

    // 边界
    // E-02 image 为空字符串视为无自定义图片
    it('T-13: image 为空字符串时使用默认占位', () => {
        const wrapper = mount(VcEmpty, {
            props: { image: '' },
        })
        expect(wrapper.find('.vc-empty__image--default').exists()).toBe(true)
    })

    // E-03 imageSize 为 0 时忽略尺寸
    it('T-14: imageSize=0 时图片 style 无数字尺寸', () => {
        const wrapper = mount(VcEmpty, {
            props: { image: 'a.png', imageSize: 0 },
        })
        const el = wrapper.find('.vc-empty__image').element as HTMLElement
        expect(el.style.width).toBe('')
        expect(el.style.height).toBe('')
    })

    // E-04 所有 slot 与 prop 都无内容时仍渲染图片占位与描述默认文案
    it('T-15: 空参挂载时仍渲染图片占位与默认描述', () => {
        const wrapper = mount(VcEmpty)
        expect(wrapper.find('.vc-empty__image').exists()).toBe(true)
        expect(wrapper.find('.vc-empty__image--default').exists()).toBe(true)
        expect(wrapper.find('.vc-empty__description').text()).toContain('暂无数据')
    })

    // 可访问性
    // A-01 根元素 role 为 status
    it('T-16: 根元素 role 为 status', () => {
        const wrapper = mount(VcEmpty)
        expect(wrapper.attributes('role')).toBe('status')
    })

    // A-02 自定义图片 alt 为空
    it('T-17: 自定义图片 alt 为空字符串', () => {
        const wrapper = mount(VcEmpty, {
            props: { image: 'a.png' },
        })
        expect(wrapper.find('img').attributes('alt')).toBe('')
    })
})
