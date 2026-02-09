export default function Home() {
  return (
    <main className="flex min-h-screen flex-col items-center justify-center p-24">
      <h1 className="text-4xl font-bold mb-4">Gitty</h1>
      <p className="text-lg text-gray-600 mb-8">
        A GitHub clone demonstrating SpiceDB authorization patterns
      </p>
      <div className="grid grid-cols-1 md:grid-cols-3 gap-6 max-w-4xl w-full">
        <div className="p-6 border rounded-lg">
          <h2 className="text-xl font-semibold mb-2">Backend API</h2>
          <p className="text-gray-500 text-sm">REST API service on port 8080</p>
        </div>
        <div className="p-6 border rounded-lg">
          <h2 className="text-xl font-semibold mb-2">Git Server</h2>
          <p className="text-gray-500 text-sm">Git protocol server on port 8081</p>
        </div>
        <div className="p-6 border rounded-lg">
          <h2 className="text-xl font-semibold mb-2">Authorization</h2>
          <p className="text-gray-500 text-sm">SpiceDB + Zitadel for auth</p>
        </div>
      </div>
    </main>
  );
}
