const ShapeStateEnum = {
    Circle: 'circle',
    Square: 'square',
};
type ShapeState = (typeof ShapeStateEnum)[keyof typeof ShapeStateEnum]

export type { ShapeState }
export default ShapeStateEnum