import {TurboModuleRegistry} from 'react-native';
import type {TurboModule} from 'react-native';

export type TaskRow = {
  id: string;
  title: string;
  category: string;
  date: string;
  dateKey: string;
  time: string | null;
  completed: boolean;
};

export type TaskSnapshot = {
  rows: Array<TaskRow>;
  completed: number;
  total: number;
  todayKey: string;
};

export interface Spec extends TurboModule {
  getSnapshot(): Promise<TaskSnapshot>;
  setThemeMode(mode: string): Promise<void>;
  setReduceMotion(enabled: boolean): Promise<void>;
  openNativeRoute(route: string, taskId: string | null): Promise<void>;
}

export default TurboModuleRegistry.getEnforcing<Spec>('KadanTasks');
