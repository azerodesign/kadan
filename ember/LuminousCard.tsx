import type {PropsWithChildren} from 'react';
import {StyleSheet, View} from 'react-native';
import {radius, space, type Palette} from './tokens';

type Props = PropsWithChildren<{
  palette: Palette;
  variant?: 'neutral' | 'ember' | 'active' | 'completed';
  lightOrigin?: {x: number; y: number};
  intensity?: number;
  lightRadius?: number;
  isDark: boolean;
}>;

export function LuminousCard({
  children, palette, isDark, variant = 'neutral',
  lightOrigin = {x: 100, y: 96}, intensity = 1, lightRadius = 82,
}: Props) {
  const lightColor = variant === 'completed' ? palette.success : palette.ember;
  const alpha = (value: number) =>
    Math.round(255 * Math.min(1, Math.max(0, value * Math.min(1, intensity)))).toString(16).padStart(2, '0');
  const at = `at ${lightOrigin.x}% ${lightOrigin.y}%`;
  const glow = [
    `radial-gradient(ellipse 30% 61% ${at}, ${palette.lightCore}${alpha(0.21)} 0%, ${palette.amber}${alpha(0.14)} 36%, transparent 100%)`,
    `radial-gradient(ellipse ${lightRadius}% 104% ${at}, ${lightColor}${alpha(variant === 'active' ? 0.57 : variant === 'completed' ? 0.25 : 0.42)} 0%, ${lightColor}${alpha(0.18)} 49%, transparent 100%)`,
  ].join(', ');
  return (
    <View style={[styles.card, {backgroundColor: palette.surface, borderColor: palette.border}]}>
      {isDark && variant !== 'neutral' && <View pointerEvents="none" style={[
        StyleSheet.absoluteFill,
        {experimental_backgroundImage: glow},
      ]} />}
      {children}
    </View>
  );
}

const styles = StyleSheet.create({
  card: {
    overflow: 'hidden',
    borderRadius: radius.feature,
    borderWidth: StyleSheet.hairlineWidth,
    padding: space.section,
  },
});
