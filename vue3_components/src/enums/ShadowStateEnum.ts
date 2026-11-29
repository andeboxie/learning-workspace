const ShadowStateEnum = {
    Always: 'always',
    Hover: 'hover',
    Never: 'never'
} as const;

// 可选：导出值类型的 union，方便在 props 类型里用 
type ShadowState = (typeof ShadowStateEnum)[keyof typeof ShadowStateEnum]
// 即 'always' | 'hover' | 'never'
export type { ShadowState };
export default ShadowStateEnum