import type { TagType } from '@/enums/TagEnum';
import type { effectType } from '@/enums/EffectEnum';
import type { SizeState } from '@/enums/SizeStateEnum';

export default interface TagProps {
    type?: TagType;
    closable?: boolean;
    color?: string;
    effect?: effectType;
    round?: boolean;
    size?: SizeState;
    disabled?: boolean;
}