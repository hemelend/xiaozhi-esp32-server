# Request Library

Current Project Use Alova As the only HTTP Request Library：

## Usage

- **Alova HTTP**：Path（src/http/request/alova.ts）
- **Example code**：src/api/foo-alova.ts and src/api/foo.ts
- **APIDocument**：https://alova.js.org/

## Profile Description

Alova Example configured：
- Automatic Token Authentication and Refresh
- Harmonize error handling and tips
- Support dynamic domain name switching
- Internal request/Response interceptor

## Use Example

```typescript
import { http } from '@/http/request/alova'

// GET request.
http.Get<ResponseType>('/api/path', {
  params: { id: 1 },
  headers: { 'Custom-Header': 'value' },
  meta: { toast: false } // Disable error notifications.
})

// POST request.
http.Post<ResponseType>('/api/path', data, {
  params: { query: 'param' },
  headers: { 'Content-Type': 'application/json' }
})
```