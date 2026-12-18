import { request } from '../api';
import type { RivalView } from './types';

export const rivalApi = {
  state: () => request<RivalView>('/api/rival'),
};
