// Nguyên nhân lỗi "Unhandled Error: window is not defined": scheduler của React đặt tác vụ render bằng
// setImmediate; khi máy tải nặng, tác vụ cuối của một file test chạy SAU khi vitest đã gỡ jsdom
// (react-dom đọc window.event nên ném ReferenceError). Bọc setImmediate để bỏ qua tác vụ đến muộn:
// lúc đó không còn gì để kiểm thử. File này phải đứng đầu setupFiles để chạy trước khi antd/react-dom nạp scheduler.
const realSetImmediate = globalThis.setImmediate
globalThis.setImmediate = (callback, ...args) =>
  realSetImmediate((...rest) => {
    if (typeof window !== 'undefined') callback(...rest)
  }, ...args)
