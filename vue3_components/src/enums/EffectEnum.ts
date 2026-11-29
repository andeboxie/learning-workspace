const EffectEnum = {
    Light: 'light',
    Dark: 'dark',
    Plain: 'plain',
}
// 导出类型定义：确保在类型检查中使用 EffectEnum 中的值
type effectType = typeof EffectEnum[keyof typeof EffectEnum];
// 即 'light' | 'dark' | 'plain'

export type { effectType };
export default EffectEnum;
