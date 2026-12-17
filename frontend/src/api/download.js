import http from './http'

export async function downloadAuthenticated(url, fallbackName = 'download') {
  const response = await http.get(url, {
    responseType: 'blob',
    rawResponse: true
  })
  const contentType = response.headers['content-type'] || 'application/octet-stream'
  const blob = new Blob([response.data], { type: contentType })
  const disposition = response.headers['content-disposition'] || ''
  let filename = fallbackName
  const encoded = /filename\*=UTF-8''([^;]+)/i.exec(disposition)
  const plain = /filename="?([^";]+)"?/i.exec(disposition)
  if (encoded?.[1]) {
    try {
      filename = decodeURIComponent(encoded[1])
    } catch {
      filename = encoded[1]
    }
  } else if (plain?.[1]) {
    filename = plain[1]
  }
  const link = document.createElement('a')
  const objectUrl = URL.createObjectURL(blob)
  link.href = objectUrl
  link.download = filename
  document.body.appendChild(link)
  link.click()
  link.remove()
  setTimeout(() => URL.revokeObjectURL(objectUrl), 2000)
}
