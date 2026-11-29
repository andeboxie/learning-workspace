import type { SizeState } from "@/enums/SizeStateEnum";
import type { ShapeState } from "@/enums/ShapeStateEnum";

export default interface AvatarProps {
    src?: string;
    size?: number | SizeState;
    shape?: ShapeState;
    icon?: string;
    alt?: string;
}