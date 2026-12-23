

---
name: rn-screen-ui-rules
description: Use when creating or editing a React Native screen or component: layout, touch targets, back and close navigation, bottom sheets, lists and accessibility.
---

# React Native screen UI rules

Follow these when building any screen. Design reference size is 390x844.

## Navigation
- Full screens get a back arrow (chevron-left) at top left, in a 44x44 touch target, with accessibilityLabel "Back".
- A close X appears only on bottom sheets and modals. Never mix the two on the same kind of screen.
- Active bottom tab uses `accentText` and semibold, inactive uses `muted`.
- A sheet has a drag handle, a title, and an X at top right.

## Layout
- Screen padding 16. Card radius 18-20, pill buttons radius 22-26.
- Use `SafeAreaView` or `useSafeAreaInsets`. Add bottom padding for the gesture bar.
- Primary action sits in a fixed bottom bar with a top border. Content scrolls above it.
- Use `FlatList` for long or repeating lists. Use `.map` only for short fixed lists.
- One primary button per screen (buttonBg fill). Secondary actions use an outlined pill.

## Touch and feedback
- Minimum touch target is 44x44 even when the icon is smaller. Use `hitSlop` where needed.
- Use `Pressable` with a pressed state, not bare `TouchableOpacity`.
- Selected state must not rely on colour alone: add a check mark, border or weight change.
- Destructive actions use `danger` and ask for confirmation.

## Accessibility
- Every icon-only button has `accessibilityLabel` and `accessibilityRole="button"`.
- Toggles use `accessibilityRole="switch"` and `accessibilityState={{checked}}`.
- Order focus top to bottom. Keep body text at 14px or larger and captions at 12px or larger.

## Simplicity
- Prefer a simple list with one clear action over a dense control panel.
- Write button labels as plain verbs ("Save", "Continue", "Enable keyboard").
- Times in am/pm.

## Checklist before finishing
1. Back vs close is consistent.
2. All targets are at least 44x44.
3. Icon buttons are labelled.
4. Works on a 360 dp wide Android phone and with a gesture bar.