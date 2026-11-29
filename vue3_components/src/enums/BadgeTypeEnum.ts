const BadgeTypeEnum = {
    Primary: 'primary',
    Success: 'success',
    Warning: 'warning',
    Danger: 'danger',
    Info: 'info',
}
// 可选：导出值类型的 union，方便在 props 类型里用 
type BadgeType = (typeof BadgeTypeEnum)[keyof typeof BadgeTypeEnum];
// 即: 'primary' | 'success' | 'warning' | 'danger' | 'info'

export type { BadgeType };
export default BadgeTypeEnum;