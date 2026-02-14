export interface DataColumn {
  key: string;
  label: string;
  type?: 'text' | 'number' | 'currency' | 'date';
  width?: string;
}

export type TableActionId = 'edit' | 'delete' | 'download' | string;

export interface TableActionButton {
  id: TableActionId;
  label: string;
  class?: 'primary' | 'secondary' | 'danger';
}

export interface TableActionEvent<T = unknown> {
  actionId: TableActionId;
  row: T;
}
