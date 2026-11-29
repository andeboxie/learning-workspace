import type { BadgeType } from "@/enums/BadgeTypeEnum";

export default interface BadgeProps {
    value?: string | number;
    max?: number;
    hidden?: boolean;
    dot?: boolean;
    type?: BadgeType;
    showZero?: boolean;
}