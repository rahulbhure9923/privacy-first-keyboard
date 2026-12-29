import React from 'react';
import {
  ArrowBigUp,
  ArrowRight,
  ArrowRightLeft,
  Check,
  ChevronLeft,
  ChevronRight,
  CornerDownLeft,
  Delete,
  Globe,
  Image,
  Keyboard,
  ListChecks,
  Lock,
  Palette,
  Shuffle,
  Vibrate,
  X,
} from 'lucide-react-native';

/** The only file that imports from lucide. Screens use <Icon name="..." />. */
const icons = {
  shuffle: Shuffle,
  swap: ArrowRightLeft,
  theme: Palette,
  guide: ListChecks,
  keyboard: Keyboard,
  keyPress: Vibrate,
  lock: Lock,
  check: Check,
  close: X,
  arrowRight: ArrowRight,
  chevronLeft: ChevronLeft,
  chevronRight: ChevronRight,
  shift: ArrowBigUp,
  backspace: Delete,
  globe: Globe,
  photo: Image,
  enter: CornerDownLeft,
} as const;

export type IconName = keyof typeof icons;

type IconProps = {
  name: IconName;
  color: string;
  size?: number;
  strokeWidth?: number;
};

export function Icon({ name, color, size = 22, strokeWidth = 2 }: IconProps) {
  const LucideIcon = icons[name];
  return <LucideIcon color={color} size={size} strokeWidth={strokeWidth} />;
}
