import {Component, useCallback, useEffect, useMemo, useRef, useState, type ReactNode} from 'react';
import {
  AccessibilityInfo, Animated, AppState, BackHandler, FlatList, Pressable,
  RefreshControl, StatusBar, StyleSheet, Text, useColorScheme, View,
} from 'react-native';
import {LuminousCard} from './LuminousCard';
import NativeTasks, {type TaskRow, type TaskSnapshot} from './specs/NativeKadanTasks';
import {dark, light, pressMs, radius, space, type, type Palette} from './tokens';

type Page = 'Hari ini' | 'Tugas' | 'Kalender';
type NativeRoute = 'capture' | 'edit' | 'focus' | 'notes' | 'chat' | 'settings';
const pages: Page[] = ['Hari ini', 'Tugas', 'Kalender'];

type Filter = 'Semua' | 'Terbuka' | 'Selesai';
const filters: Filter[] = ['Semua', 'Terbuka', 'Selesai'];

function Action({
  children, colors, onPress, reduced, selected, label,
}: {
  children: ReactNode;
  colors: Palette;
  onPress: () => void;
  reduced: boolean;
  selected?: boolean;
  label?: string;
}) {
  const scale = useRef(new Animated.Value(1)).current;
  useEffect(() => {
    if (reduced) {
      scale.stopAnimation();
      scale.setValue(1);
    }
  }, [reduced, scale]);
  const animate = (toValue: number) => {
    if (!reduced) Animated.timing(scale, {toValue, duration: pressMs, useNativeDriver: true}).start();
  };
  return (
    <Pressable accessibilityRole="button" accessibilityLabel={label}
      accessibilityState={selected === undefined ? undefined : {selected}}
      onPress={onPress} onPressIn={() => animate(0.96)} onPressOut={() => animate(1)}
      style={styles.control}>
      <Animated.View style={[styles.controlFace, {
        backgroundColor: selected ? colors.raised : colors.surface,
        borderColor: selected ? colors.primary : colors.border,
        transform: [{scale}],
      }]}>
        <Text style={[styles.controlText, label ? styles.backGlyph : undefined, {color: selected ? colors.primary : colors.text}]}>{children}</Text>
      </Animated.View>
    </Pressable>
  );
}

type LaunchProps = {reduceMotion?: boolean; themeMode?: string};

export class TaskScreen extends Component<LaunchProps, {failed: boolean}> {
  state = {failed: false};

  static getDerivedStateFromError() {
    return {failed: true};
  }

  render() {
    if (!this.state.failed) return <TaskList {...this.props} />;
    return (
      <View style={[styles.fallback, {backgroundColor: dark.background}]}>
        <StatusBar barStyle="light-content" />
        <Text accessibilityRole="header" style={[styles.section, {color: dark.text}]}>
          Pratinjau Ember belum bisa dibuka.
        </Text>
        <Action colors={dark} reduced onPress={BackHandler.exitApp}>Kembali ke Kadan</Action>
      </View>
    );
  }
}

function TaskList({reduceMotion = false, themeMode}: LaunchProps) {
  const scheme = useColorScheme();
  const isDark = themeMode === 'DARK' || (themeMode !== 'LIGHT' && scheme === 'dark');
  const colors = isDark ? dark : light;
  const [systemReduced, setSystemReduced] = useState(true);
  const [snapshot, setSnapshot] = useState<TaskSnapshot>();
  const [failed, setFailed] = useState(false);
  const [busy, setBusy] = useState(true);
  const [filter, setFilter] = useState<Filter>('Semua');
  const [page, setPage] = useState<Page>('Hari ini');
  const [calendarKey, setCalendarKey] = useState<string>();
  const [routeFailed, setRouteFailed] = useState(false);
  const generation = useRef(0);
  const reduced = reduceMotion || systemReduced;

  const reload = useCallback(async () => {
    const request = ++generation.current;
    setBusy(true);
    setFailed(false);
    try {
      const next = await NativeTasks.getSnapshot();
      if (generation.current === request) setSnapshot(next);
    } catch {
      if (generation.current === request) setFailed(true);
    } finally {
      if (generation.current === request) setBusy(false);
    }
  }, []);

  useEffect(() => {
    void reload();
    const change = AppState.addEventListener('change', state => {
      if (state === 'active') void reload();
    });
    return () => {
      generation.current += 1;
      change.remove();
    };
  }, [reload]);

  useEffect(() => {
    let current = true;
    AccessibilityInfo.isReduceMotionEnabled().then(value => {
      if (current) setSystemReduced(value);
    }).catch(() => {});
    const change = AccessibilityInfo.addEventListener('reduceMotionChanged', setSystemReduced);
    return () => { current = false; change.remove(); };
  }, []);

  const dates = useMemo(() => {
    const unique = new Map(snapshot?.rows.map(task => [task.dateKey, task.date]));
    return [...unique.entries()];
  }, [snapshot]);
  const dateKey = calendarKey ?? snapshot?.todayKey;
  const tasks = useMemo(() => snapshot?.rows.filter(task => {
    const matchesPage = page === 'Tugas' ||
      (page === 'Hari ini' && task.dateKey <= snapshot.todayKey) ||
      (page === 'Kalender' && task.dateKey === dateKey);
    return matchesPage && (filter === 'Semua' || task.completed === (filter === 'Selesai'));
  }) ?? [], [snapshot, filter, page, dateKey]);

  const openRoute = useCallback(async (route: NativeRoute, taskId: string | null = null) => {
    setRouteFailed(false);
    try {
      await NativeTasks.openNativeRoute(route, taskId);
    } catch {
      setRouteFailed(true);
    }
  }, []);

  const progress = snapshot && snapshot.total > 0
    ? Math.round(snapshot.completed / snapshot.total * 100) : 0;

  const renderTask = ({item}: {item: TaskRow}) => (
    <Pressable accessibilityRole="button" onPress={() => openRoute('edit', item.id)} accessibilityLabel={[
      item.title, item.category, item.date, item.time,
      item.completed ? 'Selesai' : 'Terbuka',
    ].filter(Boolean).join(', ')} style={[styles.task, {
      backgroundColor: colors.surface, borderColor: colors.border,
    }]}>
      <Text importantForAccessibility="no" style={[styles.indicator, {
        color: item.completed ? colors.success : colors.secondary,
        borderColor: item.completed ? colors.success : colors.secondary,
      }]}>{item.completed ? '✓' : '·'}</Text>
      <View style={styles.taskText}>
        <Text style={[styles.taskTitle, {color: colors.text}]}>{item.title}</Text>
        <Text style={[styles.meta, {color: colors.secondary}]}>
          {[item.category, item.date, item.time, item.completed ? 'Selesai' : 'Terbuka'].filter(Boolean).join(' · ')}
        </Text>
      </View>
    </Pressable>
  );

  return (
    <View style={[styles.screen, {backgroundColor: colors.background}]}>
      <StatusBar barStyle={isDark ? 'light-content' : 'dark-content'} />
      <View style={styles.top}>
        <Action colors={colors} reduced={reduced} onPress={BackHandler.exitApp} label="Kembali ke Kadan">‹</Action>
        <Text style={[styles.brand, {color: colors.primary}]}>Kadan Ember</Text>
      </View>
      <FlatList style={styles.screen}
        contentContainerStyle={styles.content}
        data={tasks}
        keyExtractor={task => task.id}
        renderItem={renderTask}
        ItemSeparatorComponent={() => <View style={styles.separator} />}
        refreshControl={<RefreshControl refreshing={busy} onRefresh={reload} tintColor={colors.primary} colors={[colors.primary]} />}
        ListHeaderComponent={
          <View style={styles.header}>
            <Text accessibilityRole="header" style={[styles.title, {color: colors.text}]}>{page === "Tugas" ? "Daftar tugas" : page}</Text>
            {page === 'Hari ini' && <View style={styles.filters}>
              <Action colors={colors} reduced={reduced} selected onPress={() => openRoute('capture')}>Tambah tugas</Action>
              <Action colors={colors} reduced={reduced} onPress={() => openRoute('focus')}>Mulai fokus</Action>
            </View>}
            {page === 'Hari ini' && <LuminousCard palette={colors} variant="ember" isDark={isDark}>
              <Text accessibilityRole="header" style={[styles.section, {color: colors.text}]}>Progres keseluruhan</Text>
              <Text style={[styles.total, {color: colors.text}]}>
                {snapshot?.total ? `${progress}%` : '—'}
              </Text>
              <Text style={[styles.caption, {color: colors.text}]}>
                {snapshot ? `${snapshot.completed} dari ${snapshot.total} tugas selesai` : 'Memuat progres…'}
              </Text>
              {snapshot && snapshot.total > 0 && <View
                accessible accessibilityRole="progressbar" accessibilityLabel="Progres keseluruhan"
                accessibilityValue={{min: 0, max: 100, now: progress}}
                style={[styles.track, {backgroundColor: colors.border}]}>
                <View style={[styles.trackFill, {width: `${progress}%`, backgroundColor: isDark ? colors.amber : colors.primary}]} />
              </View>}
            </LuminousCard>}
            {page === 'Kalender' && <View style={styles.filters}>
              <Action colors={colors} reduced={reduced} selected={dateKey === snapshot?.todayKey}
                onPress={() => setCalendarKey(undefined)}>Hari ini</Action>
              {dates.filter(([key]) => key !== snapshot?.todayKey).map(([key, date]) => (
                <Action key={key} colors={colors} reduced={reduced} selected={key === dateKey}
                  onPress={() => setCalendarKey(key)}>{date}</Action>
              ))}
            </View>}
            <View style={styles.filters}>
              <Action colors={colors} reduced={reduced} onPress={() => openRoute('notes')}>Knote</Action>
              <Action colors={colors} reduced={reduced} onPress={() => openRoute('chat')}>Chat</Action>
              <Action colors={colors} reduced={reduced} onPress={() => openRoute('settings')}>Pengaturan</Action>
            </View>
            {routeFailed && <Text accessibilityLiveRegion="polite" style={[styles.caption, {color: colors.danger}]}>
              Layar belum bisa dibuka. Coba lagi.
            </Text>}
            <View style={styles.filters}>
              {filters.map(value => <Action key={value} colors={colors} reduced={reduced}
                selected={filter === value} onPress={() => setFilter(value)}>{value}</Action>)}
            </View>
            {failed && <View accessibilityLiveRegion="polite" style={styles.header}>
              <Text style={[styles.caption, {color: colors.text}]}>Daftar tugas belum bisa dimuat.</Text>
              <Action colors={colors} reduced={reduced} onPress={reload}>Coba lagi</Action>
            </View>}
          </View>
        }
        ListEmptyComponent={failed ? undefined : <Text accessibilityLiveRegion="polite"
          style={[styles.empty, {color: colors.secondary}]}>
          {busy ? 'Memuat tugas…' : filter === 'Selesai' ? 'Belum ada tugas selesai.' :
            filter === 'Terbuka' ? 'Semua tugas sudah selesai.' : 'Belum ada tugas.'}
        </Text>}
      />
      <View style={[styles.navigation, {borderColor: colors.border}]}>
        {pages.map(value => <Action key={value} colors={colors} reduced={reduced} selected={page === value}
          onPress={() => { setPage(value); setFilter('Semua'); }}>{value}</Action>)}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  screen: {flex: 1},
  fallback: {flex: 1, justifyContent: 'center', gap: space.row, padding: space.section},
  top: {paddingHorizontal: space.inset, paddingVertical: space.sm, flexDirection: 'row', alignItems: 'center', gap: space.md},
  navigation: {flexDirection: 'row', flexWrap: 'wrap', justifyContent: 'center', gap: space.sm, padding: space.sm, borderTopWidth: StyleSheet.hairlineWidth},
  brand: {fontSize: type.body, fontWeight: '700'},
  content: {paddingHorizontal: space.inset, paddingTop: space.sm, paddingBottom: space.end},
  header: {gap: space.row, paddingBottom: space.row},
  title: {fontSize: type.display, fontWeight: '800', letterSpacing: -1.1},
  section: {fontSize: type.section, fontWeight: '600'},
  total: {fontSize: type.display, fontWeight: '800', fontVariant: ['tabular-nums'], marginTop: space.sm},
  caption: {fontSize: type.body, marginTop: space.xs},
  track: {height: 4, borderRadius: 2, marginTop: space.md, overflow: 'hidden'},
  trackFill: {height: 4, borderRadius: 2},
  filters: {flexDirection: 'row', flexWrap: 'wrap', gap: space.sm},
  control: {minWidth: 48, minHeight: 48, justifyContent: 'center', alignSelf: 'flex-start'},
  controlFace: {minHeight: 48, justifyContent: 'center', paddingHorizontal: space.md, borderRadius: radius.control, borderWidth: 1},
  controlText: {fontSize: type.meta, fontWeight: '700', textAlign: 'center'},
  backGlyph: {fontSize: type.heading},
  task: {flexDirection: 'row', alignItems: 'flex-start', gap: space.md, borderWidth: StyleSheet.hairlineWidth, borderRadius: radius.card, padding: space.row},
  indicator: {width: 22, minHeight: 22, borderWidth: 1, borderRadius: 11, textAlign: 'center', fontWeight: '700'},
  taskText: {flex: 1, gap: space.xs},
  taskTitle: {fontWeight: '700', fontSize: type.body},
  meta: {fontSize: type.meta},
  separator: {height: space.sm},
  empty: {fontSize: type.body, paddingVertical: space.inset},
});
