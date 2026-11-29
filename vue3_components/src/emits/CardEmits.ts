export default interface CardEmits {
    'update:collapsed': [collapsed: boolean];
    toggle: [collapsed: boolean];
}