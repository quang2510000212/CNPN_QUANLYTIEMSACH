import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'
import 'dayjs/locale/vi'

dayjs.extend(relativeTime)

export const POLL_INTERVAL_MS = 60_000

/** "2026-12-12T08:00:00Z" -> "2 giờ trước" */
export const timeAgo = (value) => (value ? dayjs(value).locale('vi').fromNow() : '')
