interface PlaceholderPageProps {
    title: string
    description: string
}

function PlaceholderPage({ title, description }: PlaceholderPageProps) {
    return (
        <div className="rounded-xl border border-slate-200 bg-white p-8 shadow-sm">
            <h1 className="text-2xl font-bold text-slate-900">
                {title}
            </h1>

            <p className="mt-3 text-slate-600">
                {description}
            </p>

            <div className="mt-6 rounded-lg bg-blue-50 p-4 text-sm text-blue-700">
                This page is under development.
            </div>
        </div>
    )
}

export default PlaceholderPage
