import client from './client.js'

/** Thể loại, tác giả, NXB dùng chung một dạng API: { id, name, description }. */
export const CATALOG_RESOURCES = {
  categories: '/api/categories',
  authors: '/api/authors',
  publishers: '/api/publishers',
}

const path = (resource) => CATALOG_RESOURCES[resource]

export const fetchCatalog = (resource) => client.get(path(resource)).then((r) => r.data)

export const createCatalogItem = (resource, data) =>
  client.post(path(resource), data).then((r) => r.data)

export const updateCatalogItem = (resource, id, data) =>
  client.put(`${path(resource)}/${id}`, data).then((r) => r.data)

export const deleteCatalogItem = (resource, id) => client.delete(`${path(resource)}/${id}`)
