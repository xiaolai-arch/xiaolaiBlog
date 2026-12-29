export interface ShowcaseProject {
  slug: string
  title: string
  subtitle: string
  description: string
  theme: string
  accent: string
  stack: string[]
  cover: string
  href: string
  github?: string
}

export const showcaseProjects: ShowcaseProject[] = [
  { slug: '3d-gallery', title: '3D 美术馆', subtitle: 'A room for images and light', description: '基于 Three.js 的实时空间画廊，把本地高清作品放入可漫游的黑色建筑里。', theme: '#15161A', accent: '#5EEAD4', stack: ['THREE.JS', 'WEBGL', 'SPATIAL'], cover: '/images/work-gallery.jpg', href: '/gallery/3d' },
  { slug: 'creative-lab', title: '创意实验室', subtitle: 'Physics, sound, and shaders', description: '收拢 GLSL、物理、声音和实时图形实验的独立工作台。', theme: '#171528', accent: '#8975FF', stack: ['GLSL', 'PHYSICS', 'WEB AUDIO'], cover: '/images/work-lab.jpg', href: '/lab' },
  { slug: 'xiaolai-blog', title: 'xiaolaiBlog', subtitle: 'A full-stack personal system', description: 'Spring Boot API 与 Vue 3 前端组成的个人知识系统，包含 AI Agent 工作流。', theme: '#E7E9F6', accent: '#1A2FFB', stack: ['SPRING BOOT', 'VUE 3', 'AI AGENT'], cover: '/images/work-system.jpg', href: '/projects' },
  { slug: 'polaroid-archive', title: '拍立得与声影档案', subtitle: 'A small archive of moving images', description: '把胶片、声音和可交互照片放进一个轻盈的数字档案盒。', theme: '#F1D6D4', accent: '#111', stack: ['INTERACTIVE', 'AUDIO', 'FILM'], cover: '/images/work-polaroid.jpg', href: '/toys/polaroid' },
]

export function nextShowcaseProject(slug: string) {
  const index = showcaseProjects.findIndex((project) => project.slug === slug)
  return showcaseProjects[(index + 1 + showcaseProjects.length) % showcaseProjects.length]
}
