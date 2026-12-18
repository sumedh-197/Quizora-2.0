import React from 'react';
import { cn } from '../../utils/cn';

const VARIANTS = {
  default: 'bg-slate-100 text-slate-700 border-slate-200',
  primary: 'bg-brand-50 text-brand-700 border-brand-200',
  success: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  warning: 'bg-amber-50 text-amber-700 border-amber-200',
  danger: 'bg-rose-50 text-rose-700 border-rose-200',
  info: 'bg-sky-50 text-sky-700 border-sky-200',
  indigo: 'bg-indigo-50 text-indigo-700 border-indigo-200',
};

const SIZES = {
  xs: 'px-2 py-0.5 text-[10px]',
  sm: 'px-2.5 py-0.5 text-xs',
  md: 'px-3 py-1 text-xs',
};

export default function Badge({ children, variant = 'default', size = 'sm', className = '' }) {
  return (
    <span
      className={cn(
        'inline-flex items-center gap-1 font-semibold rounded-full border whitespace-nowrap',
        VARIANTS[variant] || VARIANTS.default,
        SIZES[size] || SIZES.sm,
        className
      )}
    >
      {children}
    </span>
  );
}
