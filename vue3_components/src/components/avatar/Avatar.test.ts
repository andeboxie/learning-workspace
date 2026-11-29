import { mount } from '@vue/test-utils'
import { describe, it, expect } from 'vitest'
import VcAvatar from './Avatar.vue'

describe('VcAvatar', () => {
    describe('渲染与 DOM', () => {
        // B-01 根元素为 span，class 含 vc-avatar
        it('T-01: 根元素为 span 且 class 含 vc-avatar', () => {
            const wrapper = mount(VcAvatar)
            expect(wrapper.element.tagName).toBe('SPAN')
            expect(wrapper.classes()).toContain('vc-avatar')
        })

        // B-02 shape 默认 circle 时 class 含 vc-avatar--circle
        it('T-02: 默认 shape 时 class 含 vc-avatar--circle', () => {
            const wrapper = mount(VcAvatar)
            expect(wrapper.classes()).toContain('vc-avatar--circle')
        })

        // B-03 shape=square 时 class 含 vc-avatar--square
        it('T-03: shape=square 时 class 含 vc-avatar--square', () => {
            const wrapper = mount(VcAvatar, {
                props: { shape: 'square' },
            })
            expect(wrapper.classes()).toContain('vc-avatar--square')
        })

        // B-04 size 为 small 时 class 含 vc-avatar--small
        it('T-04: size=small 时 class 含 vc-avatar--small', () => {
            const wrapper = mount(VcAvatar, {
                props: { size: 'small' },
            })
            expect(wrapper.classes()).toContain('vc-avatar--small')
        })

        // B-05 size 为数字 48 时根元素 style 宽高为 48px
        it('T-05: size=48 时 style 宽高均为 48px', () => {
            const wrapper = mount(VcAvatar, {
                props: { size: 48 },
            })
            expect(wrapper.element.style.width).toBe('48px')
            expect(wrapper.element.style.height).toBe('48px')
        })
    })

    describe('图片模式', () => {
        // B-06 src 有值时渲染 img，src 属性为传入值
        it('T-06: src 有值时渲染 img 且 src 为传入值', () => {
            const wrapper = mount(VcAvatar, {
                props: { src: 'a.jpg' },
            })
            const img = wrapper.find('img')
            expect(img.exists()).toBe(true)
            expect(img.attributes('src')).toBe('a.jpg')
        })

        // B-07 alt 透传给 img 的 alt 属性
        it('T-07: alt 透传给 img 的 alt 属性', () => {
            const wrapper = mount(VcAvatar, {
                props: { src: 'a.jpg', alt: '头像' },
            })
            expect(wrapper.find('img').attributes('alt')).toBe('头像')
        })

        // B-08 src 加载失败时触发 error 事件且不再渲染 img
        it('T-08: img 触发 error 时 emit error 且 img 不再渲染', async () => {
            const wrapper = mount(VcAvatar, {
                props: { src: 'bad.jpg' },
            })
            await wrapper.find('img').trigger('error')
            const emitted = wrapper.emitted('error')
            expect(emitted).toBeTruthy()
            // 载荷应为原始 error 事件对象，而非复用 getValue 得到的空字符串
            expect(emitted![0][0]).toBeInstanceOf(Event)
            expect(wrapper.find('img').exists()).toBe(false)
        })
    })

    describe('兜底模式', () => {
        // B-09 src 无值时不渲染 img
        it('T-09: 无 src 无 icon 时不渲染 img', () => {
            const wrapper = mount(VcAvatar)
            expect(wrapper.find('img').exists()).toBe(false)
        })

        // B-10 图片加载失败后降级到兜底内容，img 不再渲染
        it('T-10: img 加载失败后不再渲染 img', async () => {
            const wrapper = mount(VcAvatar, {
                props: { src: 'bad.jpg' },
            })
            await wrapper.find('img').trigger('error')
            expect(wrapper.find('img').exists()).toBe(false)
        })

        // B-11 icon prop 有值且无 default slot 时渲染图标节点
        it('T-11: icon prop 有值时存在 vc-avatar__icon', () => {
            const wrapper = mount(VcAvatar, {
                props: { icon: 'check' },
            })
            expect(wrapper.find('.vc-avatar__icon').exists()).toBe(true)
        })

        // B-12 icon slot 覆盖 icon prop 的图标渲染
        it('T-12: 提供 icon slot 时渲染 slot 内容', () => {
            const wrapper = mount(VcAvatar, {
                slots: { icon: '<i>custom</i>' },
            })
            expect(wrapper.find('.vc-avatar__icon').html()).toContain('custom')
        })

        // B-11 icon prop 有值时渲染 VcIcon 组件本体（关联 Icon 组件）
        it('T-19: icon prop 有值时 vc-avatar__icon 内渲染出 vc-icon 与 svg', () => {
            const wrapper = mount(VcAvatar, {
                props: { icon: 'check' },
            })
            expect(wrapper.find('.vc-avatar__icon .vc-icon').exists()).toBe(true)
            expect(wrapper.find('.vc-avatar__icon svg').exists()).toBe(true)
        })
    })

    describe('尺寸数字', () => {
        // B-13 size 为数字 32 时 style 宽高均为 32px
        it('T-13: size=32 时 style 宽高均为 32px', () => {
            const wrapper = mount(VcAvatar, {
                props: { size: 32 },
            })
            expect(wrapper.element.style.width).toBe('32px')
            expect(wrapper.element.style.height).toBe('32px')
        })
    })

    describe('边界条件', () => {
        // E-02 src 为空字符串时视为无图片，不渲染 img
        it('T-14: src 为空字符串时不渲染 img', () => {
            const wrapper = mount(VcAvatar, {
                props: { src: '' },
            })
            expect(wrapper.find('img').exists()).toBe(false)
        })

        // E-03 size 为 0 时忽略数字尺寸，回退到 medium 档位且无数字尺寸 style
        it('T-15: size=0 时回退 medium 档且无数字尺寸 style', () => {
            const wrapper = mount(VcAvatar, {
                props: { size: 0 },
            })
            expect(wrapper.classes()).toContain('vc-avatar--medium')
            expect(wrapper.element.style.width).toBe('')
        })

        // E-04 无任何内容源时渲染空 Avatar 框且不报错
        it('T-16: 无任何内容源时渲染空框且不报错', () => {
            const wrapper = mount(VcAvatar)
            expect(wrapper.element.tagName).toBe('SPAN')
            expect(wrapper.classes()).toContain('vc-avatar')
        })

        // E-05 default slot 与 icon 同时存在时 default slot 优先
        it('T-17: default slot 与 icon 同传时 default slot 优先', () => {
            const wrapper = mount(VcAvatar, {
                props: { icon: 'check' },
                slots: { default: '张' },
            })
            expect(wrapper.text()).toContain('张')
            expect(wrapper.find('.vc-avatar__icon').exists()).toBe(false)
        })
    })

    describe('a11y', () => {
        // A-02 alt 无值时 img 的 alt 为空字符串
        it('T-18: 无 alt 时 img 的 alt 为空字符串', () => {
            const wrapper = mount(VcAvatar, {
                props: { src: 'a.jpg' },
            })
            expect(wrapper.find('img').attributes('alt')).toBe('')
        })

        // A-03 兜底模式且有可读内容（alt）时根元素输出 role="img" 与 aria-label
        it('T-20: 兜底模式且有 alt 时根元素有 role="img" 与 aria-label', () => {
            const wrapper = mount(VcAvatar, {
                props: { alt: '头像' },
            })
            expect(wrapper.attributes('role')).toBe('img')
            expect(wrapper.attributes('aria-label')).toBe('头像')
        })

        // A-03 图片模式下 a11y 由 img 自身承担，根元素不输出 role="img"
        it('T-21: 图片模式下根元素不加 role="img"', () => {
            const wrapper = mount(VcAvatar, {
                props: { src: 'a.jpg', alt: '头像' },
            })
            expect(wrapper.attributes('role')).toBeUndefined()
            expect(wrapper.attributes('aria-label')).toBeUndefined()
        })

        // A-04 图标模式无文字时 VcIcon 未传 ariaLabel，自动挂 aria-hidden="true" 被屏幕阅读器忽略
        it('T-22: 图标模式下 vc-icon 自动挂 aria-hidden="true"', () => {
            const wrapper = mount(VcAvatar, {
                props: { icon: 'check' },
            })
            const iconEl = wrapper.find('.vc-avatar__icon .vc-icon')
            expect(iconEl.exists()).toBe(true)
            expect(iconEl.attributes('aria-hidden')).toBe('true')
        })
    })
})
