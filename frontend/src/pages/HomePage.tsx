import { HealthStatus } from '../features/health/HealthStatus'

export function HomePage() {
  return (
    <main className="mx-auto flex min-h-screen w-full max-w-4xl flex-col gap-8 px-6 py-16">
      <section>
        <p className="mb-3 text-sm font-semibold uppercase tracking-widest text-indigo-600">
          Ecommerce Fullstack
        </p>
        <h1 className="text-4xl font-bold tracking-tight text-slate-900">
          Nền tảng thương mại điện tử
        </h1>
        <p className="mt-4 max-w-2xl text-lg text-slate-600">
          Phase 1 đã khởi tạo frontend React, TypeScript, Vite và kết nối API thật.
        </p>
      </section>
      <section aria-labelledby="health-title" className="rounded-2xl bg-white p-6 shadow-sm ring-1 ring-slate-200">
        <h2 id="health-title" className="mb-4 text-xl font-semibold text-slate-900">
          Trạng thái hệ thống
        </h2>
        <HealthStatus />
      </section>
    </main>
  )
}
