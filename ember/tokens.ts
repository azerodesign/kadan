export const dark = {
  background: '#100E0D',
  surface: '#191614',
  raised: '#24201D',
  primary: '#F47732',
  ember: '#C34B18',
  amber: '#FFB46E',
  lightCore: '#FFE0B8',
  text: '#FFF6EF',
  secondary: '#BDB0A6',
  border: '#39312C',
  success: '#75C99A',
  danger: '#F07878',
};

export type Palette = typeof dark;

// Provisional accessible warm light palette for the experimental screen.
export const light: Palette = {
  background: '#FBF5EF',
  surface: '#FFF9F3',
  raised: '#F4E6DB',
  primary: '#A43612',
  ember: '#B94318',
  amber: '#F29B60',
  lightCore: '#FFD7AF',
  text: '#281C16',
  secondary: '#695046',
  border: '#D9C5B7',
  success: '#256342',
  danger: '#A93230',
};

export const space = {xs: 4, sm: 8, md: 12, row: 16, inset: 20, section: 24, large: 32, huge: 40, end: 48};
export const radius = {control: 12, card: 18, feature: 28};
export const type = {display: 38, heading: 24, section: 19, body: 16, meta: 13};
export const pressMs = 120;
