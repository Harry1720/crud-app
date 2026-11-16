import { Injectable } from '@angular/core';
import { CustomerCategory, CustomerEvent } from '../models/customer.models';

@Injectable({ providedIn: 'root' })
export class CustomerEventService {
readonly categories: CustomerCategory[] = [
    { name: 'Âm nhạc', icon: '♫', count: 18, tone: 'lavender', image: 'https://images.unsplash.com/photo-1501386761578-eac5c94b800a?auto=format&fit=crop&w=900&q=85', description: 'Đêm nhạc, concert và những giai điệu đáng nhớ.' },
    { name: 'Nghệ thuật', icon: '✳', count: 9, tone: 'peach', image: 'https://images.unsplash.com/photo-1579783902614-a3fb3927b6a5?auto=format&fit=crop&w=900&q=85', description: 'Triển lãm, sáng tạo và những góc nhìn mới.' },
    { name: 'Ẩm thực', icon: '◉', count: 12, tone: 'mint', image: 'https://images.unsplash.com/photo-1555939594-58d7cb561ad1?auto=format&fit=crop&w=900&q=85', description: 'Hương vị địa phương và trải nghiệm bàn tiệc.' },
    { name: 'Hội thảo', icon: '▤', count: 7, tone: 'sky', image: 'https://images.unsplash.com/photo-1540575467063-178a50c2df87?auto=format&fit=crop&w=900&q=85', description: 'Gặp gỡ, học hỏi và cùng chia sẻ ý tưởng.' },
    { name: 'Ngoài trời', icon: '☼', count: 6, tone: 'lime', image: 'https://images.unsplash.com/photo-1470252649378-9c29740c9fa8?auto=format&fit=crop&w=900&q=85', description: 'Tạm rời phố thị, tận hưởng không khí trong lành.' },
  ];

readonly events: CustomerEvent[] = [
    {
      id: 1, title: 'Saigon Rooftop Sessions', category: 'Âm nhạc', date: 'Thứ Bảy, 24 tháng 10 · 19:30', dateValue: '2026-10-24', venue: 'The Lighthouse Rooftop', city: 'Quận 1, TP. Hồ Chí Minh', price: 350000, badge: 'ĐƯỢC YÊU THÍCH',
      image: 'https://images.unsplash.com/photo-1501386761578-eac5c94b800a?auto=format&fit=crop&w=1200&q=85',
      description: 'Một đêm nhạc giữa lòng thành phố với những nghệ sĩ indie được yêu thích, ánh đèn rooftop và khung cảnh Sài Gòn về đêm. Hãy đến sớm để thưởng thức đồ uống và tìm cho mình một góc ngắm thành phố.',
      tickets: [{ name: 'Vé tiêu chuẩn', description: 'Vào cửa sự kiện, chỗ đứng tự do', price: 350000, remaining: 42 }, { name: 'Vé ưu tiên', description: 'Lối vào riêng và 1 đồ uống', price: 590000, remaining: 16 }],
    },
    {
      id: 2, title: 'The Art of Slow Living', category: 'Nghệ thuật', date: 'Chủ Nhật, 25 tháng 10 · 10:00', dateValue: '2026-10-25', venue: 'The Factory Contemporary Arts', city: 'Thảo Điền, TP. Hồ Chí Minh', price: 180000, badge: 'SẮP DIỄN RA',
      image: 'https://images.unsplash.com/photo-1579783902614-a3fb3927b6a5?auto=format&fit=crop&w=1200&q=85',
      description: 'Một buổi triển lãm và trò chuyện về nghệ thuật sống chậm, kết hợp hoạt động sáng tạo dành cho tất cả mọi người.',
      tickets: [{ name: 'Vé tham quan', description: 'Tham quan triển lãm trong ngày', price: 180000, remaining: 35 }, { name: 'Vé workshop', description: 'Bao gồm vé tham quan và workshop', price: 320000, remaining: 12 }],
    },
    {
      id: 3, title: 'Taste of Saigon: The Market', category: 'Ẩm thực', date: 'Thứ Bảy, 31 tháng 10 · 16:00', dateValue: '2026-10-31', venue: 'Bason Riverside Park', city: 'Quận 1, TP. Hồ Chí Minh', price: 0,
      image: 'https://images.unsplash.com/photo-1555939594-58d7cb561ad1?auto=format&fit=crop&w=1200&q=85',
      description: 'Phiên chợ cuối tuần quy tụ những món ngon và sản phẩm thủ công từ các thương hiệu địa phương. Vào cửa tự do, bạn chỉ trả phí cho món mình chọn.',
      tickets: [{ name: 'Vé vào cửa', description: 'Đăng ký giữ chỗ miễn phí', price: 0, remaining: 100 }],
    },
    {
      id: 4, title: 'Design Futures Vietnam', category: 'Hội thảo', date: 'Thứ Sáu, 06 tháng 11 · 09:00', dateValue: '2026-11-06', venue: 'Thiskyhall Sala Convention', city: 'Thủ Đức, TP. Hồ Chí Minh', price: 490000,
      image: 'https://images.unsplash.com/photo-1540575467063-178a50c2df87?auto=format&fit=crop&w=1200&q=85',
      description: 'Các nhà thiết kế và chuyên gia cùng chia sẻ về tương lai của thiết kế tại Việt Nam qua những câu chuyện thực tế và phiên hỏi đáp mở.',
      tickets: [{ name: 'Vé thường', description: 'Tham dự các phiên hội thảo', price: 490000, remaining: 62 }, { name: 'Vé networking', description: 'Hội thảo và phiên kết nối khách mời', price: 790000, remaining: 20 }],
    },
    {
      id: 5, title: 'Chạm vào thiên nhiên', category: 'Ngoài trời', date: 'Chủ Nhật, 08 tháng 11 · 07:00', dateValue: '2026-11-08', venue: 'The Green Farm', city: 'Củ Chi, TP. Hồ Chí Minh', price: 220000,
      image: 'https://images.unsplash.com/photo-1470252649378-9c29740c9fa8?auto=format&fit=crop&w=1200&q=85',
      description: 'Một ngày hít thở không khí trong lành với hoạt động đi bộ, chăm vườn và bữa trưa tại nông trại xanh ngoại thành.',
      tickets: [{ name: 'Vé trải nghiệm', description: 'Hoạt động trong ngày và bữa trưa', price: 220000, remaining: 28 }],
    },
    {
      id: 6, title: 'Đêm nhạc bên sông', category: 'Âm nhạc', date: 'Thứ Bảy, 14 tháng 11 · 18:30', dateValue: '2026-11-14', venue: 'Bến Bình Đông', city: 'Quận 8, TP. Hồ Chí Minh', price: 250000,
      image: 'https://images.unsplash.com/photo-1470229722913-7c0e2dbbafd3?auto=format&fit=crop&w=1200&q=85',
      description: 'Những giai điệu acoustic bên bờ sông, không gian gần gũi và một buổi tối thư thả cùng bạn bè.',
      tickets: [{ name: 'Vé thường', description: 'Khu vực khán giả chung', price: 250000, remaining: 54 }, { name: 'Vé gần sân khấu', description: 'Khu vực gần sân khấu', price: 420000, remaining: 18 }],
    },
  ];
}
