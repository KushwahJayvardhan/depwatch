import { useRef, useState } from 'react'

const ALLOWED_NAMES = new Set(['package.json', 'pom.xml', 'requirements.txt'])
const MAX_BYTES = 1_048_576 // 1 MB — mirrors server limit; real enforcement is server-side

interface Props {
  onUpload: (file: File, projectName: string) => void
  loading: boolean
}

export function UploadDropzone({ onUpload, loading }: Props) {
  const [projectName, setProjectName] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [dragging, setDragging] = useState(false)
  const inputRef = useRef<HTMLInputElement>(null)

  const validate = (file: File): string | null => {
    if (!ALLOWED_NAMES.has(file.name.toLowerCase())) {
      return `Unsupported file. Accepted: ${[...ALLOWED_NAMES].join(', ')}`
    }
    if (file.size > MAX_BYTES) return 'File exceeds 1 MB limit'
    return null
  }

  const handleFile = (file: File) => {
    const err = validate(file)
    if (err) { setError(err); return }
    if (!projectName.trim()) { setError('Enter a project name first'); return }
    setError(null)
    onUpload(file, projectName.trim())
  }

  return (
    <div className="upload-zone">
      <input
        type="text"
        placeholder="Project name"
        value={projectName}
        onChange={e => setProjectName(e.target.value)}
        className="upload-zone__name"
        maxLength={100}
      />
      <div
        className={`upload-zone__drop ${dragging ? 'upload-zone__drop--active' : ''}`}
        onClick={() => inputRef.current?.click()}
        onDragOver={e => { e.preventDefault(); setDragging(true) }}
        onDragLeave={() => setDragging(false)}
        onDrop={e => {
          e.preventDefault()
          setDragging(false)
          const file = e.dataTransfer.files[0]
          if (file) handleFile(file)
        }}
      >
        <p>Drop <code>package.json</code>, <code>pom.xml</code>, or <code>requirements.txt</code> here</p>
        <p>or <button type="button" disabled={loading}>browse</button></p>
        <input
          ref={inputRef}
          type="file"
          hidden
          accept=".json,.xml,.txt"
          onChange={e => {
            const file = e.target.files?.[0]
            if (file) handleFile(file)
            e.target.value = ''
          }}
        />
      </div>
      {error && <p className="upload-zone__error">{error}</p>}
    </div>
  )
}
