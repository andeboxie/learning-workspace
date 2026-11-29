import { mount } from '@vue/test-utils'
import { describe, it, expect } from 'vitest'
import VcCard from './Card.vue'

describe('VcCard', () => {
    // 渲染与 DOM
    // B-01 根元素为 div，class 含 vc-card
    it('T-01: 根元素为 div 且 class 含 vc-card', () => {
        const wrapper = mount(VcCard)
        expect(wrapper.element.tagName).toBe('DIV')
        expect(wrapper.classes()).toContain('vc-card')
    })

    // B-02 默认 shadow 为 always
    it('T-02: 默认 shadow 时 class 含 vc-card--shadow-always', () => {
        const wrapper = mount(VcCard)
        expect(wrapper.classes()).toContain('vc-card--shadow-always')
    })

    // B-03 shadow=hover
    it('T-03: shadow=hover 时 class 含 vc-card--shadow-hover', () => {
        const wrapper = mount(VcCard, {
            props: { shadow: 'hover' },
        })
        expect(wrapper.classes()).toContain('vc-card--shadow-hover')
    })

    // B-04 shadow=never
    it('T-04: shadow=never 时 class 含 vc-card--shadow-never', () => {
        const wrapper = mount(VcCard, {
            props: { shadow: 'never' },
        })
        expect(wrapper.classes()).toContain('vc-card--shadow-never')
    })

    // B-05 border=false 时 class 含 vc-card--no-border
    it('T-05: border=false 时 class 含 vc-card--no-border', () => {
        const wrapper = mount(VcCard, {
            props: { border: false },
        })
        expect(wrapper.classes()).toContain('vc-card--no-border')
    })

    // B-06 headerClass 有值时合并到头部节点
    it('T-06: headerClass 有值时头部 class 含该值', () => {
        const wrapper = mount(VcCard, {
            props: { title: '标题', headerClass: 'my-header' },
        })
        expect(wrapper.find('.vc-card__header').classes()).toContain('my-header')
    })

    // 头部
    // B-07 title 有值时渲染头部节点
    it('T-07: title 有值时存在 vc-card__header', () => {
        const wrapper = mount(VcCard, {
            props: { title: '标题' },
        })
        expect(wrapper.find('.vc-card__header').exists()).toBe(true)
    })

    // B-08 title 有值时渲染标题文本
    it('T-08: title 有值时存在 vc-card__title 且含文本', () => {
        const wrapper = mount(VcCard, {
            props: { title: '标题' },
        })
        const title = wrapper.find('.vc-card__title')
        expect(title.exists()).toBe(true)
        expect(title.text()).toContain('标题')
    })

    // B-09 title slot 覆盖 title prop
    it('T-09: title slot 存在时渲染自定义内容', () => {
        const wrapper = mount(VcCard, {
            slots: { title: '<span>自定义</span>' },
        })
        expect(wrapper.find('.vc-card__title').text()).toContain('自定义')
    })

    // B-10 extra slot 渲染到头部右侧
    it('T-10: extra slot 存在时存在 vc-card__extra 且含按钮', () => {
        const wrapper = mount(VcCard, {
            slots: { extra: '<button>更多</button>' },
        })
        const extra = wrapper.find('.vc-card__extra')
        expect(extra.exists()).toBe(true)
        expect(extra.find('button').text()).toBe('更多')
    })

    // B-11 无 title 无 slots 时不渲染头部
    it('T-11: 无 title 无 slots 时不存在 vc-card__header', () => {
        const wrapper = mount(VcCard)
        expect(wrapper.find('.vc-card__header').exists()).toBe(false)
    })

    // 正文
    // B-12 正文节点 class 含 vc-card__body
    it('T-12: 存在 vc-card__body', () => {
        const wrapper = mount(VcCard)
        expect(wrapper.find('.vc-card__body').exists()).toBe(true)
    })

    // B-13 bodyStyle 合并到正文节点 style
    it('T-13: bodyStyle 有值时正文 style 含该值', () => {
        const wrapper = mount(VcCard, {
            props: { bodyStyle: { padding: '20px' } },
        })
        expect(wrapper.find('.vc-card__body').attributes('style')).toContain('padding: 20px')
    })

    // B-14 默认 slot 渲染在正文内部
    it('T-14: 默认 slot 内容渲染在正文内', () => {
        const wrapper = mount(VcCard, {
            slots: { default: '<p>内容</p>' },
        })
        expect(wrapper.find('.vc-card__body').text()).toContain('内容')
    })

    // 边界条件
    // E-01 title 与 title slot 同时传入时 slot 优先
    it('T-15: title 与 title slot 同传时 slot 优先', () => {
        const wrapper = mount(VcCard, {
            props: { title: 'A' },
            slots: { title: '<span>B</span>' },
        })
        const title = wrapper.find('.vc-card__title')
        expect(title.text()).toContain('B')
        expect(title.text()).not.toContain('A')
    })

    // E-02 title 为空字符串视为无标题
    it('T-16: title 为空字符串时不渲染 vc-card__title', () => {
        const wrapper = mount(VcCard, {
            props: { title: '' },
        })
        expect(wrapper.find('.vc-card__title').exists()).toBe(false)
    })

    // E-05 仅 extra slot 有内容时仍渲染头部
    it('T-17: 仅 extra slot 时仍渲染头部节点', () => {
        const wrapper = mount(VcCard, {
            slots: { extra: '<button>X</button>' },
        })
        expect(wrapper.find('.vc-card__header').exists()).toBe(true)
    })

    // 可访问性
    // A-01 根元素 role 为 article
    it('T-18: 根元素 role 为 article', () => {
        const wrapper = mount(VcCard)
        expect(wrapper.attributes('role')).toBe('article')
    })

    // 折叠
    // B-16 折叠生效时头部内渲染切换按钮
    it('T-19: collapsible=true 且有标题时存在 vc-card__toggle', () => {
        const wrapper = mount(VcCard, {
            props: { collapsible: true, title: '标题' },
        })
        expect(wrapper.find('.vc-card__header .vc-card__toggle').exists()).toBe(true)
    })

    // B-17 切换按钮为原生 button，type 为 button
    it('T-20: 切换按钮为 button 且 type 为 button', () => {
        const wrapper = mount(VcCard, {
            props: { collapsible: true, title: '标题' },
        })
        const toggle = wrapper.find('.vc-card__toggle')
        expect(toggle.element.tagName).toBe('BUTTON')
        expect(toggle.attributes('type')).toBe('button')
    })

    // B-18 折叠生效且 collapsed=true 时不渲染正文
    it('T-21: collapsible=true 且 collapsed=true 时不存在 vc-card__body', () => {
        const wrapper = mount(VcCard, {
            props: { collapsible: true, collapsed: true, title: '标题' },
        })
        expect(wrapper.find('.vc-card__body').exists()).toBe(false)
    })

    // B-19 折叠生效但 collapsed=false 时正文正常渲染
    it('T-22: collapsible=true 且 collapsed=false 时存在 vc-card__body', () => {
        const wrapper = mount(VcCard, {
            props: { collapsible: true, collapsed: false, title: '标题' },
        })
        expect(wrapper.find('.vc-card__body').exists()).toBe(true)
    })

    // B-20 折叠生效且 collapsed=true 时根节点带 collapsed class
    it('T-23: 折叠生效时根元素 class 含 vc-card--collapsed', () => {
        const wrapper = mount(VcCard, {
            props: { collapsible: true, collapsed: true, title: '标题' },
        })
        expect(wrapper.classes()).toContain('vc-card--collapsed')
    })

    // B-21 点击切换按钮时 emit update:collapsed 与 toggle
    it('T-24: 点击切换按钮时 emit update:collapsed 与 toggle', async () => {
        const wrapper = mount(VcCard, {
            props: { collapsible: true, title: '标题' },
        })
        await wrapper.find('.vc-card__toggle').trigger('click')
        expect(wrapper.emitted('update:collapsed')).toEqual([[true]])
        expect(wrapper.emitted('toggle')).toEqual([[true]])
    })

    // B-22 未启用折叠时不渲染切换按钮
    it('T-25: collapsible=false 时不存在 vc-card__toggle', () => {
        const wrapper = mount(VcCard, {
            props: { collapsible: false, title: '标题' },
        })
        expect(wrapper.find('.vc-card__toggle').exists()).toBe(false)
    })

    // E-06 collapsed=true 但 collapsible=false 时折叠不生效
    it('T-26: collapsible=false 时 collapsed=true 不生效', () => {
        const wrapper = mount(VcCard, {
            props: { collapsible: false, collapsed: true, title: '标题' },
        })
        expect(wrapper.find('.vc-card__body').exists()).toBe(true)
        expect(wrapper.classes()).not.toContain('vc-card--collapsed')
    })

    // E-07 折叠启用但无头部时折叠不生效
    it('T-27: collapsible=true 但无头部时正文仍渲染且无切换按钮', () => {
        const wrapper = mount(VcCard, {
            props: { collapsible: true, collapsed: true },
        })
        expect(wrapper.find('.vc-card__body').exists()).toBe(true)
        expect(wrapper.find('.vc-card__toggle').exists()).toBe(false)
    })

    // E-08 连续点击两次载荷依次为 true、false（需模拟 v-model 回写，否则 props.collapsed 恒为 false）
    it('T-28: 连续点击切换按钮时载荷依次为 true、false', async () => {
        const wrapper = mount(VcCard, {
            props: {
                collapsible: true,
                title: '标题',
                // 模拟 v-model：父组件收到 update:collapsed 后回写 collapsed
                'onUpdate:collapsed': async (val: boolean) => {
                    await wrapper.setProps({ collapsed: val })
                },
            },
        })
        const toggle = wrapper.find('.vc-card__toggle')
        await toggle.trigger('click')
        await toggle.trigger('click')
        expect(wrapper.emitted('update:collapsed')).toEqual([[true], [false]])
    })

    // E-09 仅有 extra slot 时头部与切换按钮仍渲染，正文折叠
    it('T-29: 仅有 extra slot 且折叠时头部与切换按钮存在、正文不存在', () => {
        const wrapper = mount(VcCard, {
            props: { collapsible: true, collapsed: true },
            slots: { extra: '<button>X</button>' },
        })
        expect(wrapper.find('.vc-card__header').exists()).toBe(true)
        expect(wrapper.find('.vc-card__toggle').exists()).toBe(true)
        expect(wrapper.find('.vc-card__body').exists()).toBe(false)
    })

    // A-04 展开态切换按钮可访问名为 收起
    it('T-30: 展开态切换按钮 aria-label 为 收起', () => {
        const wrapper = mount(VcCard, {
            props: { collapsible: true, collapsed: false, title: '标题' },
        })
        expect(wrapper.find('.vc-card__toggle').attributes('aria-label')).toBe('收起')
    })

    // A-04 折叠态切换按钮可访问名为 展开
    it('T-31: 折叠态切换按钮 aria-label 为 展开', () => {
        const wrapper = mount(VcCard, {
            props: { collapsible: true, collapsed: true, title: '标题' },
        })
        expect(wrapper.find('.vc-card__toggle').attributes('aria-label')).toBe('展开')
    })

    // A-05 展开态 aria-expanded 为 true
    it('T-32: 展开态切换按钮 aria-expanded 为 true', () => {
        const wrapper = mount(VcCard, {
            props: { collapsible: true, collapsed: false, title: '标题' },
        })
        expect(wrapper.find('.vc-card__toggle').attributes('aria-expanded')).toBe('true')
    })

    // A-05 折叠态 aria-expanded 为 false
    it('T-33: 折叠态切换按钮 aria-expanded 为 false', () => {
        const wrapper = mount(VcCard, {
            props: { collapsible: true, collapsed: true, title: '标题' },
        })
        expect(wrapper.find('.vc-card__toggle').attributes('aria-expanded')).toBe('false')
    })

    // 分割线
    // B-23 divider=true 且有头部时头部 class 含 vc-card__header--divider
    it('T-34: divider=true 时头部 class 含 vc-card__header--divider', () => {
        const wrapper = mount(VcCard, {
            props: { divider: true, title: '标题' },
        })
        expect(wrapper.find('.vc-card__header').classes()).toContain('vc-card__header--divider')
    })

    // B-24 默认 divider=false 时头部 class 不含 divider 段
    it('T-35: 默认 divider 时头部 class 不含 vc-card__header--divider', () => {
        const wrapper = mount(VcCard, {
            props: { title: '标题' },
        })
        expect(wrapper.find('.vc-card__header').classes()).not.toContain('vc-card__header--divider')
    })

    // B-25 正文折叠不影响分割线，头部 class 仍含 divider 段
    it('T-36: 折叠生效时头部 class 仍含 vc-card__header--divider', () => {
        const wrapper = mount(VcCard, {
            props: { divider: true, collapsible: true, collapsed: true, title: '标题' },
        })
        expect(wrapper.find('.vc-card__header').classes()).toContain('vc-card__header--divider')
    })

    // E-10 divider=true 但无头部时不产生任何 divider class
    it('T-37: 无头部时 divider 不产生 class', () => {
        const wrapper = mount(VcCard, {
            props: { divider: true },
        })
        expect(wrapper.find('.vc-card__header').exists()).toBe(false)
        expect(wrapper.classes()).not.toContain('vc-card__header--divider')
    })
})
