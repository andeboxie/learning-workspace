import type { ShadowState } from '@/enums/ShadowStateEnum';

export default interface CardProps {
    title?: string;
    shadow?: ShadowState;
    border?: boolean;
    bodyStyle?: Record<string, string | number>;
    headerClass?: string;
    collapsible?: boolean;
    collapsed?: boolean;
    divider?: boolean;
}
