const TagEnum = {
    Primary: 'primary',
    Success: 'success',
    Warning: 'warning',
    Danger: 'danger',
    Info: 'info',
}

// 导出类型定义：确保在类型检查中使用 TextColorEnum 中的值
type TagType = typeof TagEnum[keyof typeof TagEnum];
// 即 'primary' | 'success' | 'warning' | 'danger' | 'info'

export type { TagType };
export default TagEnum;
