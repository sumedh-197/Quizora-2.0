import React, { memo, useCallback, useEffect, useMemo, useState } from 'react';
import {
  Database,
  Table2,
  Columns3,
  Link2,
  KeyRound,
  ShieldCheck,
  Search,
  Maximize2,
  ChevronDown,
  ChevronUp,
  UserCheck,
  GraduationCap,
  FileCheck2,
  Clock,
  Bell,
  MessageSquareHeart,
  BookOpen,
  Settings,
  AlertTriangle,
  ArrowRight,
  Menu,
  X,
  ChevronsDownUp,
  ChevronsUpDown,
} from 'lucide-react';
import schemaRecords from '../../data/databaseSchemaRecords.json';
import {
  DB_SECTIONS,
  DB_SYSTEM_PROPERTIES,
  DB_STATISTICS,
  DB_ARCHITECTURE_NODES,
  DB_ARCHITECTURE_PILLARS,
  DB_MODULE_NAMES,
  DB_MODULES,
  DB_CONSTRAINTS,
  DB_INDEXING_HIGHLIGHTS,
  DB_INTEGRITY_IMPLEMENTED,
  DB_SECURITY_DOCUMENTED,
  DB_SECURITY_RECOMMENDATIONS,
  DB_OPERATION_WORKFLOWS,
  DB_CRUD_PILLARS,
  DB_DESIGN_STRENGTHS,
  DB_DESIGN_TRADEOFFS,
} from '../../data/databaseDocumentationMeta';
import ErDiagramModal from '../../components/public/ErDiagramModal';
import { APP_CONFIG } from '../../services/api/config';

const ER_DIAGRAM_PATH = '/assets/database/er-diagram.jpg';

const STAT_ICONS = {
  tables: Table2,
  columns: Columns3,
  fk: Link2,
  pk: KeyRound,
  uq: ShieldCheck,
  idx: Search,
};

const MODULE_ICONS = {
  identity: UserCheck,
  academic: GraduationCap,
  assessment: FileCheck2,
  attempts: Clock,
  notifications: Bell,
  support: MessageSquareHeart,
  knowledge: BookOpen,
  system: Settings,
};

const KEY_BADGE_CLASS = {
  PK: 'bg-amber-100 text-amber-800 border-amber-200',
  FK: 'bg-indigo-100 text-indigo-800 border-indigo-200',
  UQ: 'bg-emerald-100 text-emerald-800 border-emerald-200',
  IDX: 'bg-slate-200 text-slate-700 border-slate-300',
  Logical: 'bg-pink-100 text-pink-800 border-pink-200',
  Declared: 'bg-indigo-100 text-indigo-800 border-indigo-200',
  Inferred: 'bg-pink-100 text-pink-800 border-pink-200',
};

function KeyBadge({ label }) {
  return (
    <span
      className={`inline-block text-[10px] font-bold px-1.5 py-0.5 rounded border mr-1 leading-tight ${
        KEY_BADGE_CLASS[label] || 'bg-slate-100 text-slate-700 border-slate-200'
      }`}
    >
      {label}
    </span>
  );
}

function SectionHeading({ number, title, subtitle }) {
  return (
    <div className="flex items-start gap-3 mb-4">
      <span className="w-8 h-8 rounded-xl bg-brand-600 text-white text-sm font-extrabold flex items-center justify-center shrink-0 shadow-sm tabular-nums">
        {number}
      </span>
      <div className="min-w-0">
        <h2 className="text-lg sm:text-xl font-extrabold text-slate-900 tracking-tight leading-snug">
          {title}
        </h2>
        {subtitle && (
          <p className="text-xs sm:text-sm text-slate-500 mt-0.5 leading-relaxed">{subtitle}</p>
        )}
      </div>
    </div>
  );
}

const TableAccordionItem = memo(function TableAccordionItem({
  table,
  isOpen,
  onToggle,
  onJumpToTable,
}) {
  return (
    <div
      id={table.id}
      className="scroll-mt-20 bg-white rounded-2xl border border-slate-200/90 shadow-sm overflow-hidden transition-colors"
    >
      <button
        type="button"
        onClick={() => onToggle(table.id)}
        aria-expanded={isOpen}
        className={`w-full px-4 sm:px-5 py-3.5 text-left flex flex-wrap items-center gap-2.5 transition-colors focus:outline-none focus-visible:ring-2 focus-visible:ring-brand-500 ${
          isOpen ? 'bg-brand-50/70 border-b border-brand-100' : 'hover:bg-slate-50'
        }`}
      >
        <span className="w-7 h-7 rounded-lg bg-brand-600 text-white text-xs font-bold flex items-center justify-center shrink-0 tabular-nums">
          {table.srNo}
        </span>
        <span className="font-mono text-sm font-bold text-slate-900">{table.name}</span>
        <span className="text-xs font-medium text-slate-500">{table.module}</span>
        <span className="text-xs text-slate-400 tabular-nums">· {table.columnsCount} columns</span>
        <span className="ml-auto text-brand-600 shrink-0">
          {isOpen ? <ChevronUp className="w-4 h-4" /> : <ChevronDown className="w-4 h-4" />}
        </span>
      </button>

      {isOpen && (
        <div className="p-4 sm:p-5 space-y-4">
          <p className="text-xs sm:text-sm font-medium text-slate-600">{table.purpose}</p>

          {/* 10-column schema table */}
          <div className="overflow-x-auto border border-slate-200 rounded-xl">
            <table className="w-full text-left border-collapse text-xs">
              <thead>
                <tr className="bg-brand-50 text-slate-900 border-b border-slate-200">
                  <th className="px-3 py-2 font-bold whitespace-nowrap">Sr. No.</th>
                  <th className="px-3 py-2 font-bold whitespace-nowrap">Column Name</th>
                  <th className="px-3 py-2 font-bold whitespace-nowrap">Data Type</th>
                  <th className="px-3 py-2 font-bold whitespace-nowrap">Collation</th>
                  <th className="px-3 py-2 font-bold whitespace-nowrap">Attributes</th>
                  <th className="px-3 py-2 font-bold whitespace-nowrap">Null</th>
                  <th className="px-3 py-2 font-bold whitespace-nowrap">Default</th>
                  <th className="px-3 py-2 font-bold whitespace-nowrap">Key Type</th>
                  <th className="px-3 py-2 font-bold whitespace-nowrap">Extra</th>
                  <th className="px-3 py-2 font-bold whitespace-nowrap">Comments</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {table.columns.map((col, idx) => (
                  <tr
                    key={col.name}
                    className={idx % 2 === 1 ? 'bg-slate-50/70 hover:bg-brand-50/40' : 'hover:bg-brand-50/40'}
                  >
                    <td className="px-3 py-2 text-slate-500 tabular-nums whitespace-nowrap">{col.srNo}</td>
                    <td className="px-3 py-2 font-bold text-slate-900 whitespace-nowrap">{col.name}</td>
                    <td className="px-3 py-2 font-mono text-[11px] text-slate-700 whitespace-nowrap">{col.dataType}</td>
                    <td className="px-3 py-2 text-slate-600 whitespace-nowrap">{col.collation}</td>
                    <td className="px-3 py-2 text-slate-600 whitespace-nowrap">{col.attributes}</td>
                    <td className="px-3 py-2 text-slate-600 whitespace-nowrap">{col.nullable}</td>
                    <td className="px-3 py-2 font-mono text-[11px] text-slate-700 whitespace-nowrap">{col.defaultValue}</td>
                    <td className="px-3 py-2 whitespace-nowrap">
                      {col.keys.length > 0 ? (
                        col.keys.map((k) => <KeyBadge key={k} label={k} />)
                      ) : (
                        <span className="text-slate-400">—</span>
                      )}
                    </td>
                    <td className="px-3 py-2 text-slate-600 whitespace-nowrap">{col.extra}</td>
                    <td className="px-3 py-2 text-slate-600 min-w-[180px]">{col.comments}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {/* Indexes + Relations grid */}
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-4">
            <div className="lg:col-span-7 space-y-2">
              <h4 className="text-xs font-bold uppercase tracking-wider text-slate-700">
                Indexes and keys
              </h4>
              {table.indexes.length > 0 ? (
                <div className="overflow-x-auto border border-slate-200 rounded-xl">
                  <table className="w-full text-left border-collapse text-xs">
                    <thead>
                      <tr className="bg-brand-50 text-slate-900 border-b border-slate-200">
                        <th className="px-3 py-1.5 font-bold whitespace-nowrap">Name</th>
                        <th className="px-3 py-1.5 font-bold whitespace-nowrap">Type</th>
                        <th className="px-3 py-1.5 font-bold whitespace-nowrap">Unique</th>
                        <th className="px-3 py-1.5 font-bold whitespace-nowrap">Columns</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {table.indexes.map((idxItem) => (
                        <tr key={idxItem.name} className="hover:bg-brand-50/40">
                          <td className="px-3 py-1.5 font-mono text-[11px] text-slate-800 whitespace-nowrap">{idxItem.name}</td>
                          <td className="px-3 py-1.5 text-slate-600 whitespace-nowrap">{idxItem.type}</td>
                          <td className="px-3 py-1.5 text-slate-600 whitespace-nowrap">{idxItem.unique}</td>
                          <td className="px-3 py-1.5 font-mono text-[11px] text-slate-800 whitespace-nowrap">{idxItem.columns}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              ) : (
                <p className="text-xs text-slate-500 bg-slate-50 border border-slate-200 rounded-xl px-3.5 py-2.5">
                  {table.indexesNote || 'No primary key or index is declared for this table in the source export.'}
                </p>
              )}
            </div>

            <div className="lg:col-span-5 space-y-2">
              <h4 className="text-xs font-bold uppercase tracking-wider text-slate-700">
                Foreign keys and related tables
              </h4>
              {table.relations.length > 0 ? (
                <ul className="divide-y divide-slate-100 border border-slate-200 rounded-xl px-3.5 py-1 bg-slate-50/40">
                  {table.relations.map((rel, rIdx) => {
                    if (rel.kind === 'fk' || rel.kind === 'logical_fk') {
                      return (
                        <li key={`${rel.column}-${rIdx}`} className="py-2 text-xs text-slate-700 leading-relaxed">
                          <KeyBadge label={rel.kind === 'logical_fk' ? 'Logical' : 'FK'} />
                          <code className="bg-brand-50 text-brand-700 px-1.5 py-0.5 rounded font-mono text-[11px]">
                            {rel.column}
                          </code>{' '}
                          →{' '}
                          <button
                            type="button"
                            onClick={() => onJumpToTable(rel.targetTable)}
                            className="inline-block bg-brand-50 hover:bg-brand-600 text-brand-700 hover:text-white px-1.5 py-0.5 rounded font-mono text-[11px] transition-colors"
                          >
                            {rel.targetTable}
                          </button>
                          .<code className="bg-brand-50 text-brand-700 px-1.5 py-0.5 rounded font-mono text-[11px]">
                            {rel.targetColumn}
                          </code>
                          {rel.constraint && (
                            <span className="text-[11px] text-slate-500 ml-1.5">({rel.constraint})</span>
                          )}
                        </li>
                      );
                    }
                    return (
                      <li key={`${rel.kind}-${rIdx}`} className="py-2 text-xs text-slate-700 leading-relaxed">
                        <span className="font-bold text-slate-900 mr-1.5">
                          {rel.kind === 'logical_referenced_by' ? 'Logically referenced by:' : 'Referenced by:'}
                        </span>
                        <span className="inline-flex flex-wrap gap-1 align-middle">
                          {rel.tables.map((refName) => (
                            <button
                              key={refName}
                              type="button"
                              onClick={() => onJumpToTable(refName)}
                              className="bg-brand-50 hover:bg-brand-600 text-brand-700 hover:text-white px-1.5 py-0.5 rounded font-mono text-[11px] transition-colors"
                            >
                              {refName}
                            </button>
                          ))}
                        </span>
                        {rel.note && <span className="text-[11px] text-slate-500 ml-1.5">({rel.note})</span>}
                      </li>
                    );
                  })}
                </ul>
              ) : (
                <p className="text-xs text-slate-500 bg-slate-50 border border-slate-200 rounded-xl px-3.5 py-2.5">
                  No declared or inferred relationships.
                </p>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
});

export default function AboutDatabasePage() {
  const { tables, relationships, foreignKeys, allIndexes } = schemaRecords;

  const [drawerOpen, setDrawerOpen] = useState(false);
  const [erdOpen, setErdOpen] = useState(false);
  const [activeNavId, setActiveNavId] = useState('overview');

  const [tableSearch, setTableSearch] = useState('');
  const [moduleFilter, setModuleFilter] = useState('');
  const [fkSearch, setFkSearch] = useState('');
  const [indexSearch, setIndexSearch] = useState('');

  const [openTableIds, setOpenTableIds] = useState(() => new Set());

  // Set academic documentation page title while viewing
  useEffect(() => {
    const prevTitle = document.title;
    document.title = `${APP_CONFIG.appName} | About Database`;
    return () => {
      document.title = prevTitle;
    };
  }, []);

  // Open target table if loaded directly with a #t- hash
  useEffect(() => {
    if (typeof window === 'undefined') return;
    const hash = window.location.hash;
    if (hash.startsWith('#t-')) {
      const targetId = hash.slice(1);
      setOpenTableIds((prev) => new Set(prev).add(targetId));
      setTimeout(() => {
        document.getElementById(targetId)?.scrollIntoView({ behavior: 'smooth', block: 'start' });
      }, 80);
    } else if (hash.length > 1) {
      const secId = hash.slice(1);
      setTimeout(() => {
        document.getElementById(secId)?.scrollIntoView({ behavior: 'smooth', block: 'start' });
      }, 80);
    }
  }, []);

  // IntersectionObserver ScrollSpy for sidebar active state
  useEffect(() => {
    if (typeof IntersectionObserver === 'undefined') return undefined;
    const targets = document.querySelectorAll('[data-db-spy="true"]');
    if (!targets.length) return undefined;

    const io = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            setActiveNavId(entry.target.id);
          }
        });
      },
      { rootMargin: '-18% 0px -72% 0px' }
    );

    targets.forEach((el) => io.observe(el));
    return () => io.disconnect();
  }, []);

  const filteredTables = useMemo(() => {
    const q = tableSearch.trim().toLowerCase();
    return tables.filter((t) => {
      if (moduleFilter && t.module !== moduleFilter) return false;
      if (!q) return true;
      return (t.searchIndex || `${t.name} ${t.purpose}`).toLowerCase().includes(q);
    });
  }, [tables, tableSearch, moduleFilter]);

  const filteredFks = useMemo(() => {
    const q = fkSearch.trim().toLowerCase();
    if (!q) return foreignKeys;
    return foreignKeys.filter((fk) =>
      `${fk.childTable} ${fk.column} ${fk.parentTable} ${fk.referencedColumn} ${fk.constraintName}`
        .toLowerCase()
        .includes(q)
    );
  }, [foreignKeys, fkSearch]);

  const filteredIndexes = useMemo(() => {
    const q = indexSearch.trim().toLowerCase();
    if (!q) return allIndexes;
    return allIndexes.filter((idx) =>
      `${idx.tableName} ${idx.indexName} ${idx.columns} ${idx.indexType} ${idx.uniqueness}`
        .toLowerCase()
        .includes(q)
    );
  }, [allIndexes, indexSearch]);

  const toggleTable = useCallback((id) => {
    setOpenTableIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  }, []);

  const expandAllTables = useCallback(() => {
    setOpenTableIds(new Set(filteredTables.map((t) => t.id)));
  }, [filteredTables]);

  const collapseAllTables = useCallback(() => {
    setOpenTableIds(new Set());
  }, []);

  const jumpToSection = useCallback((sectionId) => {
    setDrawerOpen(false);
    const el = document.getElementById(sectionId);
    if (el) {
      el.scrollIntoView({ behavior: 'smooth', block: 'start' });
      window.history.replaceState(null, '', `#${sectionId}`);
    }
  }, []);

  const jumpToTable = useCallback((tableName) => {
    setDrawerOpen(false);
    const id = tableName.startsWith('t-') ? tableName : `t-${tableName}`;
    // Ensure table isn't hidden by active filters when explicitly jumped to
    setTableSearch('');
    setModuleFilter('');
    setOpenTableIds((prev) => new Set(prev).add(id));
    setTimeout(() => {
      const el = document.getElementById(id);
      if (el) {
        el.scrollIntoView({ behavior: 'smooth', block: 'start' });
        window.history.replaceState(null, '', `#${id}`);
      }
    }, 50);
  }, []);

  const renderNavList = () => (
    <div className="space-y-4">
      <div>
        <p className="px-2.5 mb-1.5 text-[11px] font-bold uppercase tracking-wider text-slate-400">
          Sections
        </p>
        <div className="space-y-0.5">
          {DB_SECTIONS.map((sec) => {
            const isActive = activeNavId === sec.id;
            return (
              <button
                key={sec.id}
                type="button"
                onClick={() => jumpToSection(sec.id)}
                className={`w-full flex items-center gap-2.5 px-2.5 py-1.5 rounded-lg text-left text-xs font-medium transition-colors ${
                  isActive
                    ? 'bg-brand-600 text-white shadow-sm'
                    : 'text-slate-700 hover:bg-brand-50 hover:text-brand-700'
                }`}
              >
                <span
                  className={`w-5 h-5 rounded-md flex items-center justify-center text-[10.5px] font-bold shrink-0 tabular-nums ${
                    isActive ? 'bg-white/20 text-white' : 'bg-slate-100 text-slate-500'
                  }`}
                >
                  {sec.num}
                </span>
                <span className="truncate">{sec.title}</span>
              </button>
            );
          })}
        </div>
      </div>

      <div>
        <p className="px-2.5 mb-1.5 text-[11px] font-bold uppercase tracking-wider text-slate-400">
          Tables (30)
        </p>
        <div className="space-y-0.5">
          {tables.map((t) => {
            const isActive = activeNavId === t.id;
            return (
              <button
                key={t.id}
                type="button"
                onClick={() => jumpToTable(t.name)}
                className={`w-full flex items-center gap-2.5 px-2.5 py-1.5 rounded-lg text-left text-xs transition-colors ${
                  isActive
                    ? 'bg-brand-600 text-white shadow-sm font-semibold'
                    : 'text-slate-700 hover:bg-brand-50 hover:text-brand-700'
                }`}
              >
                <span
                  className={`w-5 h-5 rounded-md flex items-center justify-center text-[10px] font-bold shrink-0 tabular-nums ${
                    isActive ? 'bg-white/20 text-white' : 'bg-slate-100 text-slate-500'
                  }`}
                >
                  {t.srNo}
                </span>
                <span className="font-mono text-[11.5px] truncate">{t.name}</span>
              </button>
            );
          })}
        </div>
      </div>
    </div>
  );

  return (
    <div className="max-w-[1440px] mx-auto px-4 sm:px-6 lg:px-8 py-8 sm:py-10">
      {/* Mobile / Tablet Documentation Drawer Trigger */}
      <div className="xl:hidden mb-5 flex items-center justify-between gap-3 bg-white border border-slate-200 rounded-2xl px-4 py-3 shadow-sm">
        <div className="flex items-center gap-2.5">
          <div className="w-8 h-8 rounded-lg bg-brand-50 border border-brand-100 text-brand-600 flex items-center justify-center">
            <Database className="w-4 h-4" />
          </div>
          <div>
            <p className="text-xs font-bold text-slate-900">{APP_CONFIG.appName} Database Reference</p>
            <p className="text-[11px] text-slate-500">15 sections · 30 tables</p>
          </div>
        </div>
        <button
          type="button"
          onClick={() => setDrawerOpen(true)}
          className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-navy-900 text-white text-xs font-semibold hover:bg-brand-600 transition-colors"
        >
          <Menu className="w-4 h-4" />
          <span>Index</span>
        </button>
      </div>

      {/* Mobile / Tablet Slide-over Navigation Drawer */}
      {drawerOpen && (
        <div className="fixed inset-0 z-50 xl:hidden flex">
          <div
            className="fixed inset-0 bg-slate-900/50"
            onClick={() => setDrawerOpen(false)}
          />
          <aside className="relative z-10 w-[300px] max-w-[85vw] h-full bg-white shadow-2xl overflow-y-auto p-4">
            <div className="flex items-center justify-between pb-3 mb-3 border-b border-slate-200">
              <strong className="text-sm font-extrabold text-slate-900">
                {APP_CONFIG.appName} Database
              </strong>
              <button
                type="button"
                onClick={() => setDrawerOpen(false)}
                aria-label="Close database navigation"
                className="w-8 h-8 rounded-lg border border-slate-200 flex items-center justify-center text-slate-600 hover:bg-slate-100"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
            {renderNavList()}
          </aside>
        </div>
      )}

      {/* Two-Column Documentation Layout: Left Sticky Sidebar + Main Content */}
      <div className="flex items-start gap-7">
        {/* Left-side Sticky Documentation Sidebar (Desktop XL+) */}
        <aside
          aria-label="Database documentation navigation"
          className="hidden xl:block w-72 shrink-0 sticky top-20 max-h-[calc(100vh-6rem)] overflow-y-auto bg-white border border-slate-200/90 rounded-2xl p-3.5 shadow-sm"
        >
          <div className="px-2 pb-2.5 mb-2.5 border-b border-slate-100 flex items-center gap-2">
            <Database className="w-4 h-4 text-brand-600" />
            <strong className="text-xs font-extrabold uppercase tracking-wider text-slate-900">
              {APP_CONFIG.appName} Database
            </strong>
          </div>
          {renderNavList()}
        </aside>

        {/* Main Documentation Content (15 Sections) */}
        <div className="flex-1 min-w-0 space-y-10">
          {/* 1. Database Overview */}
          <section id="overview" data-db-spy="true" className="scroll-mt-20">
            <SectionHeading number={1} title="Database Overview" />
            <div className="rounded-2xl bg-gradient-to-br from-navy-900 via-brand-950 to-brand-700 text-white p-6 sm:p-8 shadow-lg grid grid-cols-1 lg:grid-cols-12 gap-6 items-center">
              <div className="lg:col-span-6 space-y-4">
                <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-white/10 border border-white/20 text-indigo-100 text-xs font-semibold">
                  <Database className="w-3.5 h-3.5" />
                  <span>{APP_CONFIG.appName} · Database Documentation</span>
                </div>
                <h1 className="text-3xl sm:text-4xl font-black tracking-tight leading-tight">
                  Database Architecture
                </h1>
                <p className="text-sm text-slate-300 leading-relaxed max-w-xl">
                  {APP_CONFIG.appName} stores its academic, assessment, authentication and support data in a normalised relational database. The Android application and the website never connect to it directly: both talk to PHP backend services, which validate each request and run every query.
                </p>
                <div className="flex flex-wrap gap-3 pt-1">
                  <button
                    type="button"
                    onClick={() => jumpToSection('structures')}
                    className="px-4 py-2.5 rounded-xl bg-white text-brand-700 hover:bg-indigo-50 text-xs sm:text-sm font-bold shadow-sm transition-colors"
                  >
                    Explore 30 tables
                  </button>
                  <button
                    type="button"
                    onClick={() => jumpToSection('erd')}
                    className="px-4 py-2.5 rounded-xl border border-white/40 text-white hover:bg-white/10 text-xs sm:text-sm font-semibold transition-colors"
                  >
                    View ER diagram
                  </button>
                </div>
              </div>

              <dl className="lg:col-span-6 grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                {DB_SYSTEM_PROPERTIES.map((prop) => (
                  <div
                    key={prop.label}
                    className="bg-white/10 border border-white/15 rounded-xl px-3.5 py-2.5"
                  >
                    <dt className="text-[11px] font-medium text-indigo-200">{prop.label}</dt>
                    <dd className="text-xs sm:text-[13px] font-bold text-white mt-0.5 break-words">
                      {prop.value}
                    </dd>
                  </div>
                ))}
              </dl>
            </div>
          </section>

          {/* 2. Database Statistics */}
          <section id="stats" data-db-spy="true" className="scroll-mt-20">
            <SectionHeading
              number={2}
              title="Database Statistics"
              subtitle="Figures verified against the supplied SQL export of 9 November 2026 (a snapshot, not live telemetry)."
            />
            <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-3">
              {DB_STATISTICS.map((stat) => {
                const Icon = STAT_ICONS[stat.iconKey] || Database;
                return (
                  <div
                    key={stat.label}
                    className="bg-white rounded-2xl border border-slate-200/90 p-4 shadow-sm flex flex-col gap-2"
                  >
                    <div className="w-9 h-9 rounded-xl bg-brand-50 border border-brand-100 text-brand-600 flex items-center justify-center">
                      <Icon className="w-4 h-4" />
                    </div>
                    <strong className="text-2xl sm:text-3xl font-black text-slate-900 tabular-nums leading-none">
                      {stat.value}
                    </strong>
                    <span className="text-xs text-slate-500 font-medium">{stat.label}</span>
                  </div>
                );
              })}
            </div>
          </section>

          {/* 3. Database Architecture */}
          <section id="architecture" data-db-spy="true" className="scroll-mt-20 space-y-3">
            <SectionHeading number={3} title="Database Architecture" />
            <div className="bg-white rounded-2xl border border-slate-200/90 p-4 shadow-sm flex flex-col md:flex-row items-stretch justify-between gap-2.5">
              {DB_ARCHITECTURE_NODES.map((node, i) => (
                <React.Fragment key={node.title}>
                  <div
                    className={`flex-1 rounded-xl border p-3.5 text-center flex flex-col justify-center ${
                      node.tone === 'brand'
                        ? 'bg-brand-50 border-brand-200 text-slate-900'
                        : node.tone === 'dark'
                        ? 'bg-navy-900 border-navy-900 text-white'
                        : 'bg-slate-50 border-slate-200 text-slate-900'
                    }`}
                  >
                    <strong className="text-sm font-bold">{node.title}</strong>
                    <span
                      className={`text-xs mt-0.5 ${
                        node.tone === 'dark' ? 'text-indigo-200' : 'text-slate-500'
                      }`}
                    >
                      {node.subtitle}
                    </span>
                  </div>
                  {i < DB_ARCHITECTURE_NODES.length - 1 && (
                    <div className="flex items-center justify-center text-brand-600 py-1 md:px-1">
                      <ArrowRight className="w-5 h-5 rotate-90 md:rotate-0" />
                    </div>
                  )}
                </React.Fragment>
              ))}
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
              {DB_ARCHITECTURE_PILLARS.map((pillar) => (
                <div
                  key={pillar.title}
                  className="bg-white rounded-2xl border border-slate-200/90 p-4 sm:p-5 shadow-sm space-y-1.5"
                >
                  <h3 className="text-sm font-bold text-slate-900">{pillar.title}</h3>
                  <p className="text-xs sm:text-[13px] text-slate-600 leading-relaxed">
                    {pillar.description}
                  </p>
                </div>
              ))}
            </div>
          </section>

          {/* 4. Functional Modules */}
          <section id="modules" data-db-spy="true" className="scroll-mt-20">
            <SectionHeading
              number={4}
              title="Functional Modules"
              subtitle="Eight modules group the 30 tables by responsibility."
            />
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3.5">
              {DB_MODULES.map((mod) => {
                const Icon = MODULE_ICONS[mod.iconKey] || Database;
                return (
                  <article
                    key={mod.num}
                    className="bg-white rounded-2xl border border-slate-200/90 p-4 shadow-sm flex flex-col gap-2"
                  >
                    <div className="flex items-center justify-between mb-1">
                      <div className="w-9 h-9 rounded-xl bg-brand-50 border border-brand-100 text-brand-600 flex items-center justify-center">
                        <Icon className="w-4 h-4" />
                      </div>
                      <span className="text-xl font-black text-brand-200 tabular-nums">{mod.num}</span>
                    </div>
                    <h3 className="text-sm font-bold text-slate-900">{mod.title}</h3>
                    <p className="text-xs text-slate-600 leading-relaxed flex-1">{mod.description}</p>
                    <small className="text-xs font-bold text-brand-600 pt-1">{mod.countLabel}</small>
                    <div className="flex flex-wrap gap-1.5 pt-1">
                      {mod.tables.map((tName) => (
                        <button
                          key={tName}
                          type="button"
                          onClick={() => jumpToTable(tName)}
                          className="px-2 py-0.5 rounded-md bg-brand-50 hover:bg-brand-600 text-brand-700 hover:text-white font-mono text-[11px] transition-colors"
                        >
                          {tName}
                        </button>
                      ))}
                    </div>
                  </article>
                );
              })}
            </div>
          </section>

          {/* 5. Entity Relationship Diagram */}
          <section id="erd" data-db-spy="true" className="scroll-mt-20">
            <SectionHeading
              number={5}
              title="Entity Relationship Diagram"
              subtitle="Select the diagram to open the full-screen viewer with zoom and pan."
            />
            <div className="bg-white rounded-2xl border border-slate-200/90 p-3 shadow-sm space-y-2.5">
              <button
                type="button"
                onClick={() => setErdOpen(true)}
                aria-label="Open ER diagram full screen"
                className="group relative block w-full rounded-xl overflow-hidden bg-white border border-slate-100 cursor-zoom-in focus:outline-none focus-visible:ring-2 focus-visible:ring-brand-500"
              >
                <img
                  src={ER_DIAGRAM_PATH}
                  alt={`${APP_CONFIG.appName} entity relationship diagram`}
                  loading="lazy"
                  decoding="async"
                  className="w-full h-auto block"
                />
                <span className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-navy-900/90 text-white text-xs font-semibold shadow-md absolute bottom-3 right-3 opacity-90 group-hover:opacity-100 transition-opacity">
                  <Maximize2 className="w-3.5 h-3.5" />
                  <span>Full-screen Zoom &amp; Pan</span>
                </span>
              </button>
              <p className="text-xs text-slate-500 px-1">
                Image shown at its original resolution and aspect ratio. Declared constraints are listed in sections 9 and 10.
              </p>
            </div>
          </section>

          {/* 6. Database Tables and Their Functions */}
          <section id="directory" data-db-spy="true" className="scroll-mt-20 space-y-3">
            <SectionHeading number={6} title="Database Tables and Their Functions" />

            <div className="bg-white rounded-2xl border border-slate-200/90 p-3 shadow-sm flex flex-wrap items-center gap-2.5">
              <div className="relative flex-1 min-w-[220px]">
                <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
                <input
                  type="search"
                  value={tableSearch}
                  onChange={(e) => setTableSearch(e.target.value)}
                  placeholder="Search tables, columns or purposes…"
                  aria-label="Search tables"
                  className="w-full pl-9 pr-3 py-2 text-xs sm:text-sm rounded-xl border border-slate-200 bg-white focus:outline-none focus:ring-2 focus:ring-brand-500/20 focus:border-brand-500"
                />
              </div>

              <select
                value={moduleFilter}
                onChange={(e) => setModuleFilter(e.target.value)}
                aria-label="Filter by module"
                className="px-3 py-2 text-xs sm:text-sm rounded-xl border border-slate-200 bg-white text-slate-700 focus:outline-none focus:ring-2 focus:ring-brand-500/20 focus:border-brand-500"
              >
                <option value="">All modules</option>
                {DB_MODULE_NAMES.map((m) => (
                  <option key={m} value={m}>
                    {m}
                  </option>
                ))}
              </select>

              <span aria-live="polite" className="text-xs font-medium text-slate-500 ml-auto px-1">
                {filteredTables.length} of {tables.length} tables
                {filteredTables.length === 0 ? ' – no match' : ''}
              </span>
            </div>

            <div className="bg-white rounded-2xl border border-slate-200/90 shadow-sm overflow-hidden">
              <div className="overflow-x-auto">
                <table className="w-full text-left border-collapse text-xs sm:text-[13px]">
                  <thead>
                    <tr className="bg-navy-900 text-white">
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap w-16">Sr. No.</th>
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap">Table Name</th>
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap">Purpose</th>
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap">Module</th>
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap text-right">Columns</th>
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap text-right">Foreign Keys</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {filteredTables.map((t, idx) => (
                      <tr
                        key={t.name}
                        className={idx % 2 === 1 ? 'bg-slate-50/70 hover:bg-brand-50/40' : 'hover:bg-brand-50/40'}
                      >
                        <td className="px-3.5 py-2.5 text-slate-500 tabular-nums">{t.srNo}</td>
                        <td className="px-3.5 py-2.5">
                          <button
                            type="button"
                            onClick={() => jumpToTable(t.name)}
                            className="px-2 py-0.5 rounded-md bg-brand-50 hover:bg-brand-600 text-brand-700 hover:text-white font-mono text-xs transition-colors"
                          >
                            {t.name}
                          </button>
                        </td>
                        <td className="px-3.5 py-2.5 text-slate-700">{t.purpose}</td>
                        <td className="px-3.5 py-2.5 text-slate-600 whitespace-nowrap">{t.module}</td>
                        <td className="px-3.5 py-2.5 text-right font-semibold text-slate-800 tabular-nums">
                          {t.columnsCount}
                        </td>
                        <td className="px-3.5 py-2.5 text-right font-semibold text-slate-800 tabular-nums">
                          {t.foreignKeysCount}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </section>

          {/* 7. Complete Table Structures */}
          <section id="structures" data-db-spy="true" className="scroll-mt-20 space-y-3">
            <SectionHeading number={7} title="Complete Table Structures" />

            <div className="bg-white rounded-2xl border border-slate-200/90 p-3 shadow-sm flex flex-wrap items-center gap-2.5">
              <button
                type="button"
                onClick={expandAllTables}
                className="inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white text-xs font-semibold transition-colors"
              >
                <ChevronsUpDown className="w-3.5 h-3.5" />
                <span>Expand All</span>
              </button>
              <button
                type="button"
                onClick={collapseAllTables}
                className="inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-xl border border-brand-600 text-brand-700 hover:bg-brand-50 text-xs font-semibold transition-colors"
              >
                <ChevronsDownUp className="w-3.5 h-3.5" />
                <span>Collapse All</span>
              </button>

              <div className="hidden sm:flex items-center gap-2.5 ml-auto text-xs text-slate-500">
                <span><KeyBadge label="PK" /> primary</span>
                <span><KeyBadge label="FK" /> foreign</span>
                <span><KeyBadge label="UQ" /> unique</span>
                <span><KeyBadge label="IDX" /> index</span>
              </div>
            </div>

            <div className="space-y-2.5">
              {filteredTables.map((t) => (
                <TableAccordionItem
                  key={t.id}
                  table={t}
                  isOpen={openTableIds.has(t.id)}
                  onToggle={toggleTable}
                  onJumpToTable={jumpToTable}
                />
              ))}
            </div>
          </section>

          {/* 8. Database Keys and Constraints */}
          <section id="constraints" data-db-spy="true" className="scroll-mt-20">
            <SectionHeading number={8} title="Database Keys and Constraints" />
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3.5">
              {DB_CONSTRAINTS.map((c) => (
                <article
                  key={c.title}
                  className="bg-white rounded-2xl border border-slate-200/90 p-4 shadow-sm flex flex-col justify-between gap-2.5"
                >
                  <div>
                    <h3 className="text-sm font-bold text-slate-900">{c.title}</h3>
                    <p className="text-xs text-slate-600 mt-1 leading-relaxed">{c.description}</p>
                  </div>
                  <div className="pt-2.5 border-t border-dashed border-slate-200 text-xs text-slate-600">
                    <strong className="block text-[11px] font-bold text-slate-900 mb-0.5">Example</strong>
                    <span>
                      {c.customExample ||
                        'Every table with a declared key uses an auto-incrementing id, e.g. users.id.'}
                    </span>
                  </div>
                </article>
              ))}
            </div>
          </section>

          {/* 9. Database Relationships */}
          <section id="relationships" data-db-spy="true" className="scroll-mt-20 space-y-2.5">
            <SectionHeading
              number={9}
              title="Database Relationships"
              subtitle="Declared relationships come from foreign key constraints. Inferred ones follow column naming only and are not enforced by the database."
            />
            <div className="bg-white rounded-2xl border border-slate-200/90 shadow-sm overflow-hidden">
              <div className="overflow-x-auto">
                <table className="w-full text-left border-collapse text-xs sm:text-[13px]">
                  <thead>
                    <tr className="bg-navy-900 text-white">
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap w-16">Sr. No.</th>
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap">Cardinality</th>
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap">Relationship</th>
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap">Through</th>
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap">Meaning</th>
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap">Basis</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {relationships.map((rel, idx) => (
                      <tr
                        key={rel.srNo}
                        className={idx % 2 === 1 ? 'bg-slate-50/70 hover:bg-brand-50/40' : 'hover:bg-brand-50/40'}
                      >
                        <td className="px-3.5 py-2.5 text-slate-500 tabular-nums">{rel.srNo}</td>
                        <td className="px-3.5 py-2.5 text-slate-700 whitespace-nowrap">{rel.cardinality}</td>
                        <td className="px-3.5 py-2.5 font-bold text-slate-900">{rel.relationship}</td>
                        <td className="px-3.5 py-2.5 font-mono text-xs text-slate-700">{rel.through}</td>
                        <td className="px-3.5 py-2.5 text-slate-600">{rel.meaning}</td>
                        <td className="px-3.5 py-2.5 whitespace-nowrap">
                          <KeyBadge label={rel.basis} />
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
            <p className="text-xs text-slate-500">
              No strict one-to-one relationship is declared. Junction tables carry a composite UNIQUE key, which prevents duplicate pairs.
            </p>
          </section>

          {/* 10. Foreign Key Reference */}
          <section id="fkref" data-db-spy="true" className="scroll-mt-20 space-y-3">
            <SectionHeading number={10} title="Foreign Key Reference" />
            <div className="bg-white rounded-2xl border border-slate-200/90 p-3 shadow-sm flex flex-wrap items-center gap-2.5">
              <div className="relative flex-1 min-w-[220px]">
                <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
                <input
                  type="search"
                  value={fkSearch}
                  onChange={(e) => setFkSearch(e.target.value)}
                  placeholder="Filter foreign keys…"
                  aria-label="Filter foreign keys"
                  className="w-full pl-9 pr-3 py-2 text-xs sm:text-sm rounded-xl border border-slate-200 bg-white focus:outline-none focus:ring-2 focus:ring-brand-500/20 focus:border-brand-500"
                />
              </div>
              <span className="text-xs font-medium text-slate-500 ml-auto px-1">
                {filteredFks.length} of {foreignKeys.length}
              </span>
            </div>

            <div className="bg-white rounded-2xl border border-slate-200/90 shadow-sm overflow-hidden">
              <div className="overflow-x-auto">
                <table className="w-full text-left border-collapse text-xs sm:text-[13px]">
                  <thead>
                    <tr className="bg-navy-900 text-white">
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap w-16">Sr. No.</th>
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap">Child Table</th>
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap">Foreign Key Column</th>
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap">Parent Table</th>
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap">Referenced Column</th>
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap">Constraint Name</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {filteredFks.map((fk, idx) => (
                      <tr
                        key={fk.constraintName + fk.srNo}
                        className={idx % 2 === 1 ? 'bg-slate-50/70 hover:bg-brand-50/40' : 'hover:bg-brand-50/40'}
                      >
                        <td className="px-3.5 py-2.5 text-slate-500 tabular-nums">{fk.srNo}</td>
                        <td className="px-3.5 py-2.5">
                          <button
                            type="button"
                            onClick={() => jumpToTable(fk.childTable)}
                            className="px-2 py-0.5 rounded-md bg-brand-50 hover:bg-brand-600 text-brand-700 hover:text-white font-mono text-xs transition-colors"
                          >
                            {fk.childTable}
                          </button>
                        </td>
                        <td className="px-3.5 py-2.5 font-mono text-xs text-slate-700">{fk.column}</td>
                        <td className="px-3.5 py-2.5">
                          <button
                            type="button"
                            onClick={() => jumpToTable(fk.parentTable)}
                            className="px-2 py-0.5 rounded-md bg-brand-50 hover:bg-brand-600 text-brand-700 hover:text-white font-mono text-xs transition-colors"
                          >
                            {fk.parentTable}
                          </button>
                        </td>
                        <td className="px-3.5 py-2.5 font-mono text-xs text-slate-700">{fk.referencedColumn}</td>
                        <td className="px-3.5 py-2.5 font-mono text-xs text-slate-700">{fk.constraintName}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </section>

          {/* 11. Database Indexing */}
          <section id="indexing" data-db-spy="true" className="scroll-mt-20 space-y-3">
            <SectionHeading
              number={11}
              title="Database Indexing"
              subtitle="Composite index column order is shown exactly as declared. Names beginning with fk_ are the indexes that back foreign keys."
            />
            <div className="bg-white rounded-2xl border border-slate-200/90 p-3 shadow-sm flex flex-wrap items-center gap-2.5">
              <div className="relative flex-1 min-w-[220px]">
                <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
                <input
                  type="search"
                  value={indexSearch}
                  onChange={(e) => setIndexSearch(e.target.value)}
                  placeholder="Filter indexes…"
                  aria-label="Filter indexes"
                  className="w-full pl-9 pr-3 py-2 text-xs sm:text-sm rounded-xl border border-slate-200 bg-white focus:outline-none focus:ring-2 focus:ring-brand-500/20 focus:border-brand-500"
                />
              </div>
              <span className="text-xs font-medium text-slate-500 ml-auto px-1">
                {filteredIndexes.length} of {allIndexes.length}
              </span>
            </div>

            <div className="bg-white rounded-2xl border border-slate-200/90 shadow-sm overflow-hidden">
              <div className="overflow-x-auto max-h-[540px]">
                <table className="w-full text-left border-collapse text-xs sm:text-[13px]">
                  <thead className="sticky top-0 z-10">
                    <tr className="bg-navy-900 text-white">
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap w-16">Sr. No.</th>
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap">Table Name</th>
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap">Index Name</th>
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap">Indexed Columns</th>
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap">Index Type</th>
                      <th className="px-3.5 py-2.5 font-semibold whitespace-nowrap">Uniqueness</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {filteredIndexes.map((idxItem, idx) => (
                      <tr
                        key={`${idxItem.tableName}-${idxItem.indexName}-${idxItem.srNo}`}
                        className={idx % 2 === 1 ? 'bg-slate-50/70 hover:bg-brand-50/40' : 'hover:bg-brand-50/40'}
                      >
                        <td className="px-3.5 py-2 text-slate-500 tabular-nums">{idxItem.srNo}</td>
                        <td className="px-3.5 py-2">
                          <button
                            type="button"
                            onClick={() => jumpToTable(idxItem.tableName)}
                            className="px-2 py-0.5 rounded-md bg-brand-50 hover:bg-brand-600 text-brand-700 hover:text-white font-mono text-xs transition-colors"
                          >
                            {idxItem.tableName}
                          </button>
                        </td>
                        <td className="px-3.5 py-2 font-mono text-xs text-slate-700">{idxItem.indexName}</td>
                        <td className="px-3.5 py-2 font-mono text-xs text-slate-700">{idxItem.columns}</td>
                        <td className="px-3.5 py-2 text-slate-600 whitespace-nowrap">{idxItem.indexType}</td>
                        <td className="px-3.5 py-2 text-slate-600 whitespace-nowrap">{idxItem.uniqueness}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
              {DB_INDEXING_HIGHLIGHTS.map((item) => (
                <div
                  key={item.title}
                  className="bg-white rounded-2xl border border-slate-200/90 p-4 shadow-sm space-y-1"
                >
                  <h3 className="text-sm font-bold text-slate-900">{item.title}</h3>
                  <p className="text-xs sm:text-[13px] text-slate-600 leading-relaxed">{item.description}</p>
                </div>
              ))}
            </div>

            <p className="text-xs text-slate-500">
              Total shown: 99 index declarations (25 primary, 17 unique, 57 secondary = 99). Five tables declare none.
            </p>
          </section>

          {/* 12. Referential Integrity */}
          <section id="integrity" data-db-spy="true" className="scroll-mt-20 space-y-3">
            <SectionHeading number={12} title="Referential Integrity" />
            <div className="grid grid-cols-1 md:grid-cols-2 gap-3.5">
              <div className="bg-white rounded-2xl border border-slate-200/90 p-5 shadow-sm space-y-2.5">
                <h3 className="text-sm font-bold text-slate-900">Implemented in the schema</h3>
                <ul className="space-y-1.5 text-xs sm:text-[13px] text-slate-600 list-disc pl-4">
                  {DB_INTEGRITY_IMPLEMENTED.map((line) => (
                    <li key={line}>{line}</li>
                  ))}
                </ul>
              </div>

              <div className="bg-white rounded-2xl border border-slate-200/90 p-5 shadow-sm space-y-2">
                <h3 className="text-sm font-bold text-slate-900">Referential actions</h3>
                <p className="text-xs sm:text-[13px] text-slate-600 leading-relaxed">
                  CASCADE, SET NULL and RESTRICT define what happens to child rows when a parent is deleted or updated. The supplied export does not state the ON DELETE or ON UPDATE rule for any constraint, so none is claimed here.
                </p>
                <p className="text-xs text-slate-500 leading-relaxed pt-1">
                  Without an explicit rule, InnoDB rejects deleting a referenced parent row (RESTRICT behaviour).
                </p>
              </div>
            </div>

            <div className="bg-amber-50/70 rounded-2xl border border-amber-200 border-l-4 border-l-amber-500 p-4 sm:p-5 shadow-sm flex items-start gap-3">
              <AlertTriangle className="w-5 h-5 text-amber-600 shrink-0 mt-0.5" />
              <div className="space-y-1">
                <h3 className="text-sm font-bold text-slate-900">Source inconsistencies</h3>
                <p className="text-xs sm:text-[13px] text-slate-700 leading-relaxed">
                  The export contains INSERT columns that are absent from the table definitions, and five tables have no declared primary key: <span className="font-mono">activity_logs</span>, <span className="font-mono">attempt_answers</span>, <span className="font-mono">help_article_translations</span>, <span className="font-mono">help_conversation_messages</span> and <span className="font-mono">profile_change_requests</span>. They are reported as exported; verify against a fresh structure-only export before reusing the schema.
                </p>
              </div>
            </div>
          </section>

          {/* 13. Database Security */}
          <section id="security" data-db-spy="true" className="scroll-mt-20">
            <SectionHeading
              number={13}
              title="Database Security"
              subtitle="Features come from the supplied documentation; runtime enforcement has not been audited."
            />
            <div className="grid grid-cols-1 md:grid-cols-2 gap-3.5">
              <div className="bg-white rounded-2xl border border-slate-200/90 p-5 shadow-sm space-y-2.5">
                <h3 className="text-sm font-bold text-slate-900">Documented as implemented</h3>
                <ul className="space-y-1.5 text-xs sm:text-[13px] text-slate-600 list-disc pl-4">
                  {DB_SECURITY_DOCUMENTED.map((item) => (
                    <li key={item.label}>
                      <strong className="text-slate-900">{item.label}</strong> {item.detail}
                    </li>
                  ))}
                </ul>
              </div>

              <div className="bg-white rounded-2xl border border-slate-200/90 p-5 shadow-sm flex flex-col justify-between gap-3">
                <div className="space-y-2.5">
                  <h3 className="text-sm font-bold text-slate-900">
                    General recommendations (not verified as implemented)
                  </h3>
                  <ul className="space-y-1.5 text-xs sm:text-[13px] text-slate-600 list-disc pl-4">
                    {DB_SECURITY_RECOMMENDATIONS.map((rec) => (
                      <li key={rec}>{rec}</li>
                    ))}
                  </ul>
                </div>
                <p className="text-xs text-slate-500 border-t border-slate-100 pt-2.5">
                  This page shows no records, credentials, tokens or personal data.
                </p>
              </div>
            </div>
          </section>

          {/* 14. Database Operations and Management */}
          <section id="operations" data-db-spy="true" className="scroll-mt-20 space-y-3.5">
            <SectionHeading
              number={14}
              title="Database Operations and Management"
              subtitle="Conceptual workflows; exact runtime order requires backend verification."
            />
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3.5">
              {DB_OPERATION_WORKFLOWS.map((wf) => (
                <article
                  key={wf.title}
                  className="bg-white rounded-2xl border border-slate-200/90 p-4 shadow-sm space-y-2"
                >
                  <h3 className="text-sm font-bold text-slate-900">{wf.title}</h3>
                  <div className="flex flex-wrap items-center gap-1.5 text-xs">
                    {wf.steps.map((step, sIdx) => (
                      <React.Fragment key={`${wf.title}-${sIdx}`}>
                        {step.type === 'table' ? (
                          <button
                            type="button"
                            onClick={() => jumpToTable(step.name)}
                            className="px-2 py-0.5 rounded-md bg-brand-50 hover:bg-brand-600 text-brand-700 hover:text-white font-mono text-[11px] transition-colors"
                          >
                            {step.name}
                          </button>
                        ) : (
                          <span className="text-xs font-medium text-slate-600">{step.text}</span>
                        )}
                        {sIdx < wf.steps.length - 1 && (
                          <span className="text-brand-600 font-bold" aria-hidden="true">→</span>
                        )}
                      </React.Fragment>
                    ))}
                  </div>
                </article>
              ))}
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-3.5">
              {DB_CRUD_PILLARS.map((item) => (
                <div
                  key={item.title}
                  className="bg-white rounded-2xl border border-slate-200/90 p-4 sm:p-5 shadow-sm space-y-1.5"
                >
                  <h3 className="text-sm font-bold text-slate-900">{item.title}</h3>
                  <p className="text-xs sm:text-[13px] text-slate-600 leading-relaxed">
                    {item.description}
                  </p>
                </div>
              ))}
            </div>
          </section>

          {/* 15. Database Design Summary */}
          <section id="summary" data-db-spy="true" className="scroll-mt-20">
            <SectionHeading number={15} title="Database Design Summary" />
            <div className="grid grid-cols-1 md:grid-cols-2 gap-3.5">
              <div className="bg-white rounded-2xl border border-slate-200/90 p-5 shadow-sm space-y-2.5">
                <h3 className="text-sm font-bold text-slate-900">Design strengths</h3>
                <ul className="space-y-1.5 text-xs sm:text-[13px] text-slate-600 list-disc pl-4">
                  {DB_DESIGN_STRENGTHS.map((s) => (
                    <li key={s}>{s}</li>
                  ))}
                </ul>
              </div>

              <div className="bg-white rounded-2xl border border-slate-200/90 p-5 shadow-sm space-y-2.5">
                <h3 className="text-sm font-bold text-slate-900">Design trade-offs</h3>
                <ul className="space-y-1.5 text-xs sm:text-[13px] text-slate-600 list-disc pl-4">
                  {DB_DESIGN_TRADEOFFS.map((t) => (
                    <li key={t}>{t}</li>
                  ))}
                </ul>
              </div>
            </div>
          </section>
        </div>
      </div>

      {/* Fullscreen ER Diagram Viewer */}
      <ErDiagramModal
        isOpen={erdOpen}
        onClose={() => setErdOpen(false)}
        imageSrc={ER_DIAGRAM_PATH}
        imageAlt={`${APP_CONFIG.appName} entity relationship diagram`}
      />
    </div>
  );
}
